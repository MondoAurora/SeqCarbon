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

@SuppressWarnings({ "rawtypes", "unchecked" })
public class SeqCarbonJobAgent extends GenAgent implements SeqCarbonConsts {

	class JobCalc {
		String entityId;
		Map<String, Object> job;
		Map<Object, Map<String, Object>> items = new TreeMap<>();
		ArrayList<Map<String, Object>> jobs = new ArrayList<>();
		Map<Object, Map<String, ArrayList<Map<String, Object>>>> jobItems = new TreeMap<>();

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
			// TODO Auto-generated method stub

		}

		void executeJobs() {
			for (Map<String, Object> j : jobs) {
				if (SQC_Planned.equals(j.get(SQC_jobStatus))) {
					Map<String, ArrayList<Map<String, Object>>> ji = jobItems.getOrDefault(j.get(XDC_id), Collections.EMPTY_MAP);
					String jt = (String) j.get(SQC_jobType);

					Object jobTargetId = ((Map) j).get(XDC_target);
					Map<String, Object> res;

					if (null != jobTargetId) {
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Vehicle")) {
							Object amount = ((Map) mi).get(SQC_amount);
							Map m = items.get(((Map) mi).get(XDC_target));
							String fuelType = Dust.access(MindAccess.Peek, "???", m, XDC_payload, "fuelType");

							res = seqCarbon.getCalcInfo(jobTargetId, SQC_Type_UsedResources, true);
							m = Dust.access(MindAccess.Get, MAP_CREATOR, res, "resource", "EngineFuel", fuelType);
							SeqCarbonUtils.mergeAmount(m, (Map<String, Object>) amount, 1.0);
						}
					}

					switch (jt) {
					case "Buy":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Material")) {
							Object amount = ((Map) mi).get(SQC_amount);
							Map m = items.get(((Map) mi).get(XDC_target));
							SeqCarbonUtils.mergeAmount(m, (Map<String, Object>) amount, 1.0);
						}
						break;
					case "Cultivation":
						for (Object mi : (Iterable) Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, ji, "Material")) {
							Object amount = ((Map) mi).get(SQC_amount);
							Object mtid = ((Map) mi).get(XDC_target);
							Map m = items.get(mtid);
							SeqCarbonUtils.mergeAmount(m, (Map<String, Object>) amount, -1.0);

							res = seqCarbon.getCalcInfo(jobTargetId, SQC_Type_UsedResources, true);
							m = Dust.access(MindAccess.Get, MAP_CREATOR, res, "resource", SQC_Type_StockMaterial, mtid);
							SeqCarbonUtils.mergeAmount(m, (Map<String, Object>) amount, 1.0);
						}
						break;
					case "Sowing":
						break;
					case "Harvesting":
						break;
					case "Transportation":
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

		if ((null != job) && !SQC_Type_Job.equals(SeqCarbonUtils.getType(job))) {
			return MindStatus.Reject;
		}

		Collection<Map<String, Object>> ei = seqCarbon.getEntityItems(entityId, false);
		if (null == ei) {
			return MindStatus.Reject;
		}

		JobCalc jc = new JobCalc(entityId, ei, job);

		switch (cmd) {
		case XDC_CMD_GEN_execute:
			jc.executeJobs();
			break;
		case SQC_calcFootprints:
			jc.calcFootprints();

			break;
		}

		seqCarbon.redirectEntityRoot(params, entityId);

		return ret;
	}

}
