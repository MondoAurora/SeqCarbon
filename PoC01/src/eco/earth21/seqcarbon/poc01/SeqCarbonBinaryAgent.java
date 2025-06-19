package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.Map;
import java.util.TreeMap;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.stream.DustStreamXlsx;

@SuppressWarnings({ "rawtypes", "unchecked" })
public class SeqCarbonBinaryAgent extends GenAgent implements SeqCarbonConsts {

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
		Map<String, Object> binary = seqCarbon.getItem(eid);

		if (!SQC_Binary.equals(SeqCarbonUtils.getType(binary))) {
			return MindStatus.Reject;
		}

		File f;

		switch (cmd) {
		case XDC_CMD_GEN_import:

			String name = DustUtils.buildKey(binary, File.separator, ".", SQC_binaryType, XDC_path);
			String ip = DustUtils.sbAppend(null, File.separator, false, entityId, Dust.access(MindAccess.Peek, ".", getConfig(), XDC_path), name).toString();
			f = new File(seqCarbon.dirEntities, ip);

			Collection<Map<String, Object>> items = seqCarbon.getEntityItems(entityId, true);

			Map<Object, Map<String, Object>> itemMap = new TreeMap<>();

			for (Map<String, Object> i : items) {
				itemMap.put(i.get(XDC_id), i);
			}

			Map<Object, Object> binaryMap = DustUtils.safeGet(binary, SQC_itemMap, SORTEDMAP_CREATOR);
			binary.put(SQC_itemMap, binaryMap);

			Map<Object, Map<String, Object>> payloads = new TreeMap<>();

			GenAgent importer = new GenAgent() {
				String type;

				@Override
				public MindStatus agentBegin(Map<String, Object> params) throws Exception {
					String beginLevel = Dust.access(MindAccess.Peek, "", params, XDC_command);
					switch (beginLevel) {
					case XDC_type:
						type = Dust.access(MindAccess.Peek, "", params, XDC_name);
						break;
					}
					return MindStatus.Accept;
				}

				@Override
				public MindStatus agentProcess(Map<String, Object> params) throws Exception {
					Map<String, Object> payload = Dust.access(MindAccess.Peek, "", params, XDC_payload);
					Object binId = payload.get("#");
					Object tId = safeGetTarget(entityId, itemMap, type, binId, binaryMap, payload);

					TreeMap<String, Object> pl = new TreeMap<>(payload);
					payloads.put(tId, pl);
					
					if ( SQC_Job.equals(type)) {
						for ( int ii = 1; ; ++ii ) {
							String prefix = SQC_JobItem + "." + ii + ".";
							Object it = payload.get(prefix + XDC_target);
							
							if ( null == it ) {
								break;
							}
							
							String jobItemBinId = binId + "." + DustUtils.cutPostfix(prefix, ".");
							Object jobItemId = safeGetTarget(entityId, itemMap, SQC_JobItem, jobItemBinId, binaryMap, null);
							
							TreeMap<String, Object> plItem = new TreeMap<>();
							plItem.put(SQC_job, binId);
							for ( Map.Entry<String, Object> epli : payload.entrySet()) {
								String k = epli.getKey();
								if ( k.startsWith(prefix) ) {
									plItem.put(k.substring(prefix.length()), epli.getValue());
								}
							}
							payloads.put(jobItemId, plItem);
						}
					}

					return MindStatus.Accept;
				}

				public Object safeGetTarget(String entityId, Map<Object, Map<String, Object>> itemMap, String type, Object binId, Map<Object, Object> binaryMap,
						Map<String, Object> payload) {
					Map<String, Object> targetItem;
					Object tId = binaryMap.get(binId);

					if (null == tId) {
						targetItem = (null == payload) ? seqCarbon.createItem(entityId, type) : seqCarbon.findByData(entityId, type, payload, true);
						tId = targetItem.get(XDC_id);
						binaryMap.put(binId, tId);
						itemMap.put(tId, targetItem);
					} else {
						targetItem = itemMap.get(tId);
					}
					return tId;
				}

				@Override
				public MindStatus agentEnd(Map<String, Object> params) throws Exception {
					type = null;
					return MindStatus.Accept;
				}
			};

//			GenAgent importer = new DustDevAgentLog("Excel import");

			DustStreamXlsx.parseWorkbook(f, importer, XDC_CMD_GEN_import, XDC_type, XDC_item);

			for (Map.Entry<Object, Map<String, Object>> pe : payloads.entrySet()) {
				Object tId = pe.getKey();
				Map<String, Object> targetItem = itemMap.get(tId);
				Map<String, Object> payload = pe.getValue();
				Object type = SeqCarbonUtils.getTypeFromId((String) tId);

				if (SQC_Entity.equals(type)) {
					Dust.log(EventLevel.Info, "hopp");
				}

				for (Map.Entry<String, Object> pve : payload.entrySet()) {
					String attKey = pve.getKey();
					if ("#".equals(attKey)) {
						continue;
					}

					String[] aa = attKey.split("\\.");
					String attId = aa[aa.length - 1];
					Object pv = pve.getValue();

					Map<String, Object> aDef = seqCarbon.getAttDef(attId, type);
					String ct = (String) aDef.getOrDefault(XDC_collType, XDC_one);
					boolean ref = DustUtils.isEqual("reference", aDef.get(XDC_type));

					Collection coll = null;

					switch (ct) {
					case XDC_arr:
						coll = new ArrayList();
						break;
					case XDC_set:
						coll = new HashSet();
						break;
					case XDC_one:
						if (ref) {
							pv = binaryMap.get(pv);
						}
						break;
					case XDC_map:
						String[] sm = ((String) pv).split(",");
						Map om = new TreeMap();
						for (String m : sm) {
							int sep = m.indexOf(":");
							String val = m.substring(sep + 1).trim();
							if (ref) {
								val = (String) binaryMap.get(val);
							}
							om.put(m.substring(0, sep).trim(), val);
						}

						pv = om;
						break;
					}

					if (null != coll) {
						String[] sc = ((String) pv).split(",");
						for (String m : sc) {
							String val = m.trim();
							if (ref) {
								val = (String) binaryMap.get(val);
							}
							coll.add(val);
						}
						pv = coll;
					}

//					if (1 < aa.length) {
//						String t = aa[0];
//						if (XDC_type.equals(type) && (SQC_JobAsset.equals(t) || SQC_JobMaterial.equals(t))) {
//
//						} else {
//
//						}
//					}

					if (null != pv) {
						Dust.access(MindAccess.Set, pv, targetItem, (Object[]) aa);
					}
				}

//				Collection<Map<String, Object>> attDefs = seqCarbon.getAttDefs(type, payload);
//
//				Map<String, Object> target = targetItem;
//				for (Map<String, Object> aDef : attDefs) {
//					String ai = (String) aDef.get(XDC_id);
//
//					if (ai.startsWith("-")) {
//						target = new TreeMap<String, Object>();
//						targetItem.put(XDC_payload, target);
//						continue;
//					}
//					Object pv = payload.get(ai);
//
//					String ct = (String) aDef.getOrDefault(XDC_collType, XDC_one);
//					boolean ref = DustUtils.isEqual("reference", aDef.get(XDC_type));
//
//					switch (ct) {
//					case XDC_arr:
//					case XDC_set:
//						String[] sc = ((String) pv).split(",");
//						List ol = DustUtils.safeGet(target, ai, ARRAY_CREATOR);
//						ol.clear();
//						for (String m : sc) {
//							String val = m.trim();
//							if (ref) {
//								val = (String) binaryMap.get(val);
//							}
//							ol.add(val);
//						}
//						break;
//					case XDC_one:
//						if (ref) {
//							pv = binaryMap.get(pv);
//						}
//						targetItem.put(ai, pv);
//						break;
//					case XDC_map:
//						String[] sm = ((String) pv).split(",");
//						Map om = DustUtils.safeGet(target, ai, SORTEDMAP_CREATOR);
//						om.clear();
//						for (String m : sm) {
//							int sep = m.indexOf(":");
//							String val = m.substring(sep + 1).trim();
//							if (ref) {
//								val = (String) binaryMap.get(val);
//							}
//							om.put(m.substring(0, sep).trim(), val);
//						}
//						break;
//					}
//				}
			}
			
			if (chkDevFlags(XDC_devFlags_test)) {
				String fn = f.getName();
				fn = "temp/" + DustUtils.cutPostfix(fn, ".") + "." + DustUtils.strTime() + XDC_FEXT_JSON;

				SeqCarbonUtils.writeJson(new File(fn), SQC_Entity, seqCarbon.getEntityItems(entityId, false));
			}

			break;

		case XDC_CMD_GEN_get:

			break;
		}

		return ret;
	}

}
