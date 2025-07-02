package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtils.MapComparator;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class SeqCarbonPropertySheetCtx implements SeqCarbonConsts {

	SeqCarbonAgent seqCarbon;
	Object protocol;
	boolean embedded;

	Map item;
	String itemId;
	String itemType;
	Map<String, ArrayList<Map<String, Object>>> refItems = new TreeMap<>();

	Map<String, Map<String, Object>> items = new TreeMap<>();

	public SeqCarbonPropertySheetCtx(SeqCarbonAgent seqCarbon, boolean embedded) {
		this.seqCarbon = seqCarbon;
		this.protocol = seqCarbon.mainProtocol;
		this.embedded = embedded;
	}

	public void setSingleItem(Map item, Collection<Map<String, Object>> allItems) {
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

		for (Map.Entry<String, ArrayList<Map<String, Object>>> re : refItems.entrySet()) {
			String sort = Dust.access(MindAccess.Peek, null, protocol, "types", re.getKey(), XDC_sort);
			if (!DustUtils.isEmpty(sort)) {
				MapComparator mc = new MapComparator(sort, ',');
				re.getValue().sort(mc);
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

	public String getItemId() {
		return itemId;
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

	public String optGetActionLink() {
		return optGetActionLink((Map) item);
	}

	public String optGetActionLink(Map i) {
		String ret = "";

		String path = ((String) i.get(XDC_id)).replace(':', '/');
		String type = SeqCarbonUtils.getType(i);

		switch (type) {
		case SQC_Type_Footprint:
			ret = " <a class=\"button\" href=\"/xbrl/" + path + "\" target=\"_blank\">XBRL -&gt;</a>";
			ret += " <a class=\"button\" href=\"/data/csv/" + path + "\">CSV -&gt;</a>";
			break;
		case SQC_Type_Product:
			ret = " <a class=\"button\" href=\"/data/graph/" + path + "\" target=\"_blank\">Graph</a>";
			break;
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

		String path = ((String) ((Map) i).get(XDC_id)).replace(':', '/');

		if (SQC_jobStatus.equals(attId) && (boolean) Dust.access(MindAccess.Check, SQC_Planned, i, SQC_jobStatus)) {
			return " <a class=\"button\" href=\"/job/execute/" + path + "\" >Execute! -&gt;</a> ";
//			return " <a class=\"button\" href=\"/job/execute/" + path + "\" target=\"_blank\">Execute! -&gt;</a> ";
		}

		Object ret = Dust.access(MindAccess.Peek, null, i, attId);
		if (null == ret) {
			ret = Dust.access(MindAccess.Peek, null, i, "payload", attId);
		}

		return valToHtml(ret);
	}

	public String strToHtml(String str) {
		if (SeqCarbonUtils.isRef(str)) {
			str = "<a href=\"/data/get/" + str.replace(XDC_SEP_ID, "/") + (embedded ? "?embedded=true" : "") + "\">" + idToString(str) + "</a>";
		}

		return str;
	}

	public String valToHtml(Object value) {
		if (null == value) {
			return "";
		}

		String ret;

		if (value instanceof Collection) {
			StringBuilder sb = new StringBuilder("<ol>");
			for (Object rc : (Collection) value) {
				DustUtils.sbAppend(sb, "", true, "<li> ", valToHtml(rc), " </li>\n");
			}
			ret = DustUtils.sbAppend(sb, "\n", true, "</ol>").toString();
		} else if (value instanceof Map) {
			StringBuilder sb = new StringBuilder("<ul>");
			for (Map.Entry<Object, Object> e : ((Map<Object, Object>) value).entrySet()) {
				DustUtils.sbAppend(sb, "", true, "<li> ", strToHtml((String) e.getKey()), ": ", valToHtml(e.getValue()), " </li>");
			}
			ret = DustUtils.sbAppend(sb, "\n", true, "</ul>").toString();
		} else {
			ret = strToHtml(DustUtils.toString(value));
		}

		return ret;
	}

	String idToString(String id) {
		String type = SeqCarbonUtils.getTypeFromId(id);

		StringBuilder sb = new StringBuilder(DustUtils.getPrefix(id, ":")).append("[").append(DustUtils.getPostfix(id, ":")).append("]: ");

		Collection<String> toStrFlds = Dust.access(MindAccess.Peek, null, protocol, "types", type, XDC_toStrFlds);
		if (null != toStrFlds) {
			Map ii = items.get(id);
			if (null != ii) {
				sb.append(DustUtils.buildKey(ii, " ", "", toStrFlds.toArray()));
			}
		} else {
			sb.append(type);
		}

		return sb.toString();
	}

}
