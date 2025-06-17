package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;

@SuppressWarnings({ /*"rawtypes",*/ "unchecked" })
public class SeqCarbonMvelCtx implements SeqCarbonConsts {

	SeqCarbonAgent seqCarbon;
	Object protocol;

	Object item;
	String itemId;
	String itemType;
	Map<String, Collection<Map<String, Object>>> refItems = new TreeMap<>();

	public SeqCarbonMvelCtx(SeqCarbonAgent seqCarbon) {
		this.seqCarbon = seqCarbon;
		this.protocol = seqCarbon.mainProtocol;
	}

	public void setSingleItem(Object item, Collection<Map<String, Object>> allItems) {
		this.item = item;

		refItems.clear();
		itemId = Dust.access(MindAccess.Peek, "", item, XDC_id);
		itemType = SeqCarbonUtils.getTypeFromId(itemId);

		for (Map<String, Object> i : allItems) {
			if (item != i) {
				if (DustUtils.isEqual("Entity", itemType) || DustUtils.findRec(itemId, i)) {
					DustUtils.safeGet(refItems, SeqCarbonUtils.getType(i), ARRAY_CREATOR).add(i);
				}
			}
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

	public Collection<Map<String, Object>> getAtts(String iType) {
		ArrayList<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();

		Collection<Map<String, Object>> aDefs = Dust.access(MindAccess.Peek, "", protocol, "types", iType, "attributes");

		for (Map<String, Object> ad : aDefs) {
			ret.add(ad);
		}

		Object payload = Dust.access(MindAccess.Peek, null, item, "payload");

		if (null != payload) {
			String plid = Dust.access(MindAccess.Peek, "", protocol, "types", iType, "payload");
			String[] pls = ((String) Dust.access(MindAccess.Peek, "", item, plid)).split("/");

			for (String pl : pls) {
				aDefs = Dust.access(MindAccess.Peek, null, protocol, "types", pl, "attributes");

				if (null != aDefs) {
					Map<String, Object> m = new HashMap<>();
					m.put(XDC_id, "-- " + pl + " --");
					ret.add(m);

					for (Map<String, Object> ad : aDefs) {
						ret.add(ad);
					}
				}
			}
		}

		return ret;
	}

	public String getItemHead() {
		return getItemHead(item);
	}

	public String optGetXbrlLink() {
		String ret = "";
		
		if ( SQC_Footprint.equals(SeqCarbonUtils.getType(item)) ) {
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
		String ret = SeqCarbonUtils.camel2Label((String) attDef.get(XDC_id));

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
						DustUtils.sbAppend(sb, "", true, "<li><a href=\"/data/get/" + rc.replace(XDC_SEP_ID, "/") + "\">" + rc + "</a></li>");
					}
					ret = DustUtils.sbAppend(sb, "\n", true, "</ol>").toString();
				} else {
					ret = "<a href=\"/data/get/" + ((String) ret).replace(XDC_SEP_ID, "/") + "\">" + ret + "</a>";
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

}
