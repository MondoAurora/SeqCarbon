package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class SeqCarbonMvelCtx implements SeqCarbonConsts {

	SeqCarbonAgent seqCarbon;
	Object protocol;

	Object item;
	String itemId;
	String itemType;
	Map<String, Collection<Map<String, Object>>> refItems = new TreeMap<>();

	Map<String, Map<String, Object>> items = new TreeMap<>();

	public SeqCarbonMvelCtx(SeqCarbonAgent seqCarbon) {
		this.seqCarbon = seqCarbon;
		this.protocol = seqCarbon.mainProtocol;
	}

	public void setSingleItem(Object item, Collection<Map<String, Object>> allItems) {
		this.item = item;

		refItems.clear();
		items.clear();
		itemId = Dust.access(MindAccess.Peek, "", item, XDC_id);
		itemType = SeqCarbonUtils.getTypeFromId(itemId);

		for (Map<String, Object> i : allItems) {
			items.put((String) i.get(XDC_id), i);
			if (item != i) {
				String type = SeqCarbonUtils.getType(i);
				boolean h = Dust.access(MindAccess.Check, "hidden", protocol, "types", type, XDC_flags);
				if (h) {
					continue;
				}
				if (DustUtils.isEqual("Entity", itemType) || DustUtils.findRec(itemId, i)) {
					DustUtils.safeGet(refItems, type, ARRAY_CREATOR).add(i);
				}
			}
		}

		ArrayList<Map<String, Object>> jl = null;
		Collection<Map<String, Object>> jil = refItems.get(SQC_Type_JobItem);

		if (null != jil) {
			for (Map<String, Object> ji : jil) {
				boolean h = Dust.access(MindAccess.Check, itemId, ji, XDC_target, XDC_id);
				if (h) {
					Map<String, Object> j = items.get(ji.get(SQC_job));

					if ((null != j) && (item != j)) {
						jl = DustUtils.safeGet(refItems, SQC_Type_Job, ARRAY_CREATOR);
						if (!jl.contains(j)) {
							jl.add(j);
						}
					}
				}
			}
		}

		if (null != jl) {
			jl.sort(new DustUtils.MapComparator(XDC_date));
		}
	}

	public Collection<String> getRefTypes() {
		return refItems.keySet();
	}

	public Collection<Map<String, Object>> getRefItems(String type) {
		return refItems.get(type);
	}

	public Collection<Map<String, Object>> getAtts() {
		return getAtts(itemType);
	}

	public Collection<Map<String, Object>> getAtts(String typeId) {
		return seqCarbon.getAttDefs(typeId, item);
	}

	public String getItemHead() {
		return getItemHead(item);
	}

	public String optGetXbrlLink() {
		String ret = "";

		if (SQC_Type_Footprint.equals(SeqCarbonUtils.getType(item))) {
			String path = itemId.replace(':', '/');
			ret = " || <a href=\"/xbrl/" + path + "\" target=\"_blank\">XBRL</a>";

		}
		return ret;
	}

	public String getItemHead(Object i) {
		Map<String, Object> aDef = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, protocol, "attributes", XDC_id);
		aDef.put(XDC_id, XDC_id);

		String ret = getValueText(i, aDef);

		return ret;
	}

	public String getAttLabel(Map<String, Object> attDef) {
		String ret = DustUtils.camel2Label((String) attDef.get(XDC_id));

		long level = Dust.access(MindAccess.Peek, 0L, attDef, "level");
		if (0 < level) {
			ret = ret + " [" + level + "]";
		}

		return ret;
	}

	public String getValueText(Map<String, Object> attDef) {
		return getValueText(item, attDef);
	}

	public String getValueText(Object i, Map<String, Object> attDef) {
		String attId = (String) attDef.get(XDC_id);

		Object ret = Dust.access(MindAccess.Peek, null, i, attId);
		if (null == ret) {
			ret = Dust.access(MindAccess.Peek, null, i, "payload", attId);
		}

		if (null != ret) {
			Map<String, Object> aDef = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, protocol, "attributes", attId);

			if (DustUtils.isEqual("reference", aDef.get(XDC_type))) {
				if (ret instanceof Collection) {
					StringBuilder sb = new StringBuilder("<ol>");
					for (String rc : ((Collection<String>) ret)) {
						DustUtils.sbAppend(sb, "", true, "<li><a href=\"/data/get/" + rc.replace(XDC_SEP_ID, "/") + "\">" + idToString(rc) + "</a></li>");
					}
					ret = DustUtils.sbAppend(sb, "\n", true, "</ol>").toString();
				} else if (ret instanceof Map) {
					StringBuilder sb = new StringBuilder("<ol>");
					boolean refKey = DustUtils.isEqual("reference", aDef.get("mapKey"));
					for (Map.Entry<Object, Object> e : ((Map<Object, Object>) ret).entrySet()) {
						String rc = (String) e.getValue();
						Object rk = refKey ? idToString((String) e.getKey()) : e.getKey();
						DustUtils.sbAppend(sb, "", true,
								"<li>\"" + rk + "\": <a href=\"/data/get/" + rc.replace(XDC_SEP_ID, "/") + "\">" + idToString(rc) + "</a></li>");
					}
					ret = DustUtils.sbAppend(sb, "\n", true, "</ol>").toString();

				} else {
					ret = "<a href=\"/data/get/" + ((String) ret).replace(XDC_SEP_ID, "/") + "\">" + idToString((String) ret) + "</a>";
				}
			} else {
				long level = Dust.access(MindAccess.Peek, 0L, attDef, "level");
				if (0 < level) {
					ret = ((String) ret).split("/")[(int) level - 1];
				}
			}
		}

		return DustUtils.toString(ret);
	}

	String idToString(String id) {
		String type = SeqCarbonUtils.getTypeFromId(id);

		StringBuilder sb = new StringBuilder(DustUtils.getPrefix(id, ":")).append(" ").append(type).append(" [").append(DustUtils.getPostfix(id, ":")).append("]");

		Collection<String> toStrFlds = Dust.access(MindAccess.Peek, null, protocol, "types", type, XDC_toStrFlds);
		if (null != toStrFlds) {
			Map ii = items.get(id);
			if (null != ii) {
				sb.append(": ").append(DustUtils.buildKey(ii, " ", "", toStrFlds.toArray()));
			}
		}

		return sb.toString();
	}

}
