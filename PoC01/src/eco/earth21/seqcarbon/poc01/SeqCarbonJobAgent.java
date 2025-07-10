package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.TreeMap;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.expr.DustExprMvelUtils;

@SuppressWarnings({ "rawtypes", "unchecked" })
public class SeqCarbonJobAgent extends GenAgent implements SeqCarbonConsts {
	
	class JobCalc {
		String entityId;
		Map<String, Object> job;
		Map<Object, Map<String, Object>> items = new TreeMap<>();
		ArrayList<Map<String, Object>> jobs = new ArrayList<>();
		Map<Object, Map<String, ArrayList<Map<String, Object>>>> jobItems = new TreeMap<>();

		Map<String, Map<String, Object>> entityInfoTable = new TreeMap<>();

		public JobCalc(String entityId, Collection<Map<String, Object>> entityItems, Map<String, Object> job) {
			this.entityId = entityId;
			this.job = job;

			for (Map<String, Object> i : entityItems) {
				items.put(i.get(XDC_id), i);
				if (SQC_Type_Job.equals(SeqCarbonUtils.getType(i))) {
					jobs.add(i);
				}
				if (SQC_Type_JobItem.equals(SeqCarbonUtils.getType(i))) {
					Dust.access(MindAccess.Insert, i, jobItems, i.get(SQC_job), i.get(SQC_jobItemType), KEY_ADD);
				}
			}

			Comparator<Map> cmp = new DustUtils.MapComparator(XDC_date);
			jobs.sort(cmp);
		}

		void calcFootprints() {

			Map<String, Map<String, Object>> infoTable = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, seqCarbon.mainProtocol, SQC_infoTables);
			entityInfoTable.clear();

			Map<String, Object> sti = new TreeMap<>();
			sti.put(XDC_type, SQC_Type_StockMaterial);

			for (Map.Entry<String, Map<String, Object>> fpe : infoTable.entrySet()) {
				String type = fpe.getKey();

				for (Map.Entry<String, Object> e : fpe.getValue().entrySet()) {
					String key = e.getKey();
					if (SQC_Type_StockMaterial.equals(type)) {
						Map<String, Object> st = seqCarbon.findByData(entityId, SQC_Type_StockMaterial, sti, false);

						if (null == st) {
							continue;
						}
						sti.put("extId", key);

						key = (String) st.get(XDC_id);
					}

					DustUtils.safeGet(entityInfoTable, type, SORTEDMAP_CREATOR).put(key, e.getValue());
				}
			}

			Collection<Map<String, Object>> prodResources = new ArrayList<>();

			for (Map<String, Object> i : seqCarbon.getEntityItems(entityId, false)) {
				if (SQC_Type_Product.equals(SeqCarbonUtils.getType(i))) {
					Map<String, Object> f = seqCarbon.getCalcInfo(i.get(XDC_id), SQC_Type_UsedResources, false);
					if (null != f) {
						prodResources.add(f);
					}
				}
			}

			for (Map<String, Object> i : prodResources) {
				Map<String, Object> r = (Map) i.get("resource");
				if (null == r) {
					continue;
				}

				String tid = (String) i.get(XDC_target);

				Map<String, Map> fp3 = Dust.access(MindAccess.Peek, null, seqCarbon.getCalcInfo(tid, SQC_Type_Footprint, false), SQC_footprintScope3);

				Map<String, Map> calcEmission = (null == fp3) ? new TreeMap<>() : SeqCarbonUtils.clone(fp3);

				for (Map.Entry<String, Object> e1 : r.entrySet()) {
					String type = e1.getKey();
					for (Map.Entry<String, Object> e2 : ((Map<String, Object>) e1.getValue()).entrySet()) {
						String res = e2.getKey();
						Map<String, Object> amount = (Map<String, Object>) e2.getValue();

						Map<String, Map<String, Object>> emissions = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, entityInfoTable, type, res);

						for (Map.Entry<String, Map<String, Object>> ee : emissions.entrySet()) {
							Map<String, Object> eev = ee.getValue();

							for (Map.Entry<String, Object> eea : eev.entrySet()) {
								String unit = eea.getKey();
								Double aVal = (Double) amount.get(unit);

								if (null != aVal) {
									Map<String, Double> eFact = (Map<String, Double>) eea.getValue();

									Map<String, Double> ea = DustUtils.safeGet(calcEmission, ee.getKey(), SORTEDMAP_CREATOR);
									SeqCarbonUtils.mergeAmount(ea, eFact, aVal);
								}
							}
						}
					}
				}

				if (!calcEmission.isEmpty()) {
					Map<String, Object> f = seqCarbon.getCalcInfo(tid, SQC_Type_Footprint, true);
					f.put(SQC_footprintTotal, calcEmission);
				}
			}
		}

		private void optAggregateScope3(Object jobTargetId, Object mi) {
			Map m;
//			m = seqCarbon.getItem((String)((Map) mi).get(XDC_target));
			m = seqCarbon.getCalcInfo(((Map) mi).get(XDC_target), SQC_Type_Footprint, false);
			if (null != m) {
				if (m.containsKey(SQC_footprintScope3)) {
					Map fpTarget = seqCarbon.getCalcInfo(jobTargetId, SQC_Type_Footprint, true);
					SeqCarbonUtils.clone(m, fpTarget, SQC_footprintTotal, SQC_footprintScope3);
				}
			}
		}

		void executeJobs() throws Exception {
			for (Map<String, Object> j : jobs) {
				if (SQC_Planned.equals(j.get(SQC_jobStatus))) {
					Object jobId = j.get(XDC_id);
					Map<String, ArrayList<Map<String, Object>>> ji = jobItems.getOrDefault(jobId, Collections.EMPTY_MAP);
					String jt = (String) j.get(SQC_jobType);

					Object jobTargetId = ((Map) j).get(XDC_target);
					Map<String, Object> jobTarget = null;
					Map<String, Object> res = seqCarbon.getCalcInfo(jobTargetId, SQC_Type_UsedResources, true);

					Map m;
					Map<String, Double> amount;

					if (null != jobTargetId) {
						jobTarget = items.get(jobTargetId);

						// store consumption in resource
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Vehicle")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							m = items.get(((Map) mi).get(XDC_target));
							String fuelType = Dust.access(MindAccess.Peek, "???", m, "fuelType");

							m = Dust.access(MindAccess.Get, MAP_CREATOR, res, "resource", "EngineFuel", fuelType);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);
						}

						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Facility")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							m = items.get(((Map) mi).get(XDC_target));
							String fuelType = Dust.access(MindAccess.Peek, "???", m, "fuelType");

							m = Dust.access(MindAccess.Get, MAP_CREATOR, res, "resource", "EngineFuel", fuelType);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);
						}

						// Incoming Scope3 FP to target (Merge)
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "ProductIn")) {
							optAggregateScope3(jobTargetId, mi);
						}

						// distribute target Scope3 FP to outgoing products by their amount (Split)
						Map scope3FP = Dust.access(MindAccess.Peek, null, seqCarbon.getCalcInfo(jobTargetId, SQC_Type_Footprint, false), SQC_footprintScope3);
						if (null != scope3FP) {
							Iterable<Map> pout = Dust.access(MindAccess.Peek, null, ji, "ProductOut");
							if (null != pout) {
								amount = new TreeMap<>();
								for (Map mi : pout) {
									SeqCarbonUtils.mergeAmount((Map<String, Double>) amount, (Map<String, Double>) mi.get(SQC_amount), 1.0); // BAD!
								}

								Map.Entry<String, Double> ae = amount.entrySet().iterator().next();
								double sum = ae.getValue();
								String unit = ae.getKey();

								for (Map mi : pout) {
									double a = Dust.access(MindAccess.Peek, 0.0, (Map<String, Double>) mi.get(SQC_amount), unit);
									double ratio = a / sum;

									Map s3FPOut = seqCarbon.getCalcInfo(mi.get(XDC_target), SQC_Type_Footprint, true);
									Map mfp = SeqCarbonUtils.clone(scope3FP);
									SeqCarbonUtils.applyRatio(mfp, ratio);
									s3FPOut.put(SQC_footprintScope3, mfp);
									s3FPOut.put(SQC_footprintTotal, SeqCarbonUtils.clone(mfp));
								}
							}
						}
					}

					String jobAction = seqCarbon.optGetJobAction(jt);

					if (null != jobAction) {
						Dust.log(EventLevel.Trace, "Executing configured action", jobAction);
						SeqCarbonJobCtx jCtx = new SeqCarbonJobCtx(seqCarbon, entityId);

						jCtx.data.put(XDC_target, jobTarget);
						jCtx.data.put(SQC_job, j);
						jCtx.data.put("JobItems", ji);
						Object result = DustExprMvelUtils.eval(jobAction, jCtx.data);

						Dust.log(EventLevel.Trace, "Result", result);
					}

					switch (jt) {
					case "Buy":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Material")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							m = items.get(((Map) mi).get(XDC_target));
							m = DustUtils.safeGet(m, SQC_amount, SORTEDMAP_CREATOR);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);
						}
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "ProductIn")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							Object miId = ((Map) mi).get(XDC_target);
							m = seqCarbon.getItem((String) miId);
							jobTarget.put("productType", m.get("productType"));
							SeqCarbonUtils.clone(m, jobTarget, XDC_payload);

							if (null == amount) {
								amount = (Map<String, Double>) ((Map) m).get(SQC_amount);
							}
							m = DustUtils.safeGet(jobTarget, SQC_amount, SORTEDMAP_CREATOR);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);

							m = seqCarbon.getCalcInfo(miId, SQC_Type_Footprint, false);
							if (null != m) {
								Map fpTarget = seqCarbon.getCalcInfo(jobTargetId, SQC_Type_Footprint, true);
								SeqCarbonUtils.clone(m, fpTarget, SQC_footprintTotal, SQC_footprintScope3);
								SeqCarbonUtils.clone(m, fpTarget, SQC_footprintTotal, SQC_footprintTotal);
							}
						}
						String ta = Dust.access(MindAccess.Peek, null, ji, "Target", 0, XDC_target);
						if (null != ta) {
							jobTarget.put("facility", ta);
						}
						if ((null != jobTarget) && SQC_Type_Product.equals(SeqCarbonUtils.getType(jobTarget))) {
							jobTarget.put(SQC_startJob, jobId);
						}
						break;
					case "Cultivation":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Material")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							Object mtid = ((Map) mi).get(XDC_target);
							m = items.get(mtid);
							m = DustUtils.safeGet(m, SQC_amount, SORTEDMAP_CREATOR);
							SeqCarbonUtils.mergeAmount(m, amount, -1.0);

							m = Dust.access(MindAccess.Get, MAP_CREATOR, res, "resource", SQC_Type_StockMaterial, mtid);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);
						}
						break;
					case "Sowing":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Material")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							Object mtid = ((Map) mi).get(XDC_target);
							m = Dust.access(MindAccess.Get, MAP_CREATOR, res, "resource", SQC_Type_StockMaterial, mtid);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);

							m = items.get(((Map) mi).get(XDC_target));
							m = DustUtils.safeGet(m, SQC_amount, SORTEDMAP_CREATOR);
							SeqCarbonUtils.mergeAmount(m, amount, -1.0);
						}

						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Target")) {
							Object mtid = ((Map) mi).get(XDC_target);
							Map<String, Object> resTarget = seqCarbon.getCalcInfo(mtid, SQC_Type_UsedResources, true);

							SeqCarbonUtils.clone(res, resTarget, "resource");
						}
						break;
					case "Harvesting":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "ProductOut")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							Object mtid = ((Map) mi).get(XDC_target);
							m = items.get(mtid);

							m.put(SQC_startJob, jobId);

							if (DustUtils.isEqual(jobTarget.get("productType"), m.get("productType"))) {
								jobTarget.put("yield", mtid);

								SeqCarbonUtils.clone(jobTarget, m, XDC_payload);

								Map<String, Object> resTarget = seqCarbon.getCalcInfo(mtid, SQC_Type_UsedResources, true);

								SeqCarbonUtils.clone(res, resTarget, "resource");
							}

							m = DustUtils.safeGet(m, SQC_amount, SORTEDMAP_CREATOR);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);

						}
						break;
					case "Transport":
						String target = Dust.access(MindAccess.Peek, null, ji, "Target", 0, XDC_target);

						jobTarget.put("facility", target);

						break;
					case "Split":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "ProductOut")) {
							amount = (Map<String, Double>) ((Map) mi).get(SQC_amount);
							Object miId = ((Map) mi).get(XDC_target);
							m = seqCarbon.getItem((String) miId);
							m.put("productType", jobTarget.get("productType"));
							SeqCarbonUtils.clone(jobTarget, m, XDC_payload);
							String ta1 = Dust.access(MindAccess.Peek, null, ji, "Target", 0, XDC_target);
							if (null != ta1) {
								m.put("facility", ta1);
							}
							if (SQC_Type_Product.equals(SeqCarbonUtils.getType(miId))) {
								m.put(SQC_startJob, jobId);
							}

							if (null == amount) {
								amount = (Map<String, Double>) ((Map) m).get(SQC_amount);
							}
							m = DustUtils.safeGet(m, SQC_amount, SORTEDMAP_CREATOR);
							SeqCarbonUtils.mergeAmount(m, amount, 1.0);

//							m = seqCarbon.getCalcInfo(miId, SQC_Type_Footprint, false);
//							if (null != m) {
//								Map fpTarget = seqCarbon.getCalcInfo(jobTargetId, SQC_Type_Footprint, true);
//								SeqCarbonUtils.clone(m, fpTarget, SQC_footprintTotal, SQC_footprintScope3);
//							}
						}

						if (SQC_Type_Product.equals(SeqCarbonUtils.getType(jobTargetId))) {
							jobTarget.put(SQC_endJob, jobId);
						}

						break;
					case "Merge":
						break;
					case "Sell":
						jobTarget.put(SQC_endJob, jobId);
						jobTarget.remove("facility");
						calcFootprints();
						break;
					}

					j.put(SQC_jobStatus, SQC_Done);
				}

				if (j.equals(job)) {
					break;
				}
			}
		}

	}

	SeqCarbonAgent seqCarbon;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		String str;

		str = Dust.access(MindAccess.Peek, ".", params, SQC_seqCarbon);

		seqCarbon = Dust.getAgent(str);

		return MindStatus.Accept;
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		MindStatus ret = MindStatus.Accept;

		String c = Dust.access(MindAccess.Peek, "", params, XDC_command);
		int cmdSplit = c.indexOf("/");
		String cmd = c.substring(0, cmdSplit);
		String eid = c.substring(cmdSplit + 1).replace('/', ':');
		String entityId = DustUtils.getPrefix(eid, ":");
		Map<String, Object> job = seqCarbon.getItem(eid);

		Collection<Map<String, Object>> ei = seqCarbon.getEntityItems(entityId, false);
		if (null == ei) {
			return MindStatus.Reject;
		}

		JobCalc jc = new JobCalc(entityId, ei, job);

		boolean redirectRoot = false;
		String postfix = null;

		switch (cmd) {
		case XDC_CMD_GEN_execute:
			if ((null != job) && !SQC_Type_Job.equals(SeqCarbonUtils.getType(job))) {
				return MindStatus.Reject;
			}

			jc.executeJobs();
			redirectRoot = true;
			eid = entityId;
			postfix = "#refItem_Job";
			break;
		case SQC_calcFootprints:
			jc.calcFootprints();
//			redirectRoot = true;
//			eid = entityId;
			break;
		}

		seqCarbon.redirectEntityRoot(params, eid, redirectRoot, postfix);

		return ret;
	}

}
