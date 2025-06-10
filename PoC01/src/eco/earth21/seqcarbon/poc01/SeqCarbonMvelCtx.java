package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;

@SuppressWarnings("unchecked")
public class SeqCarbonMvelCtx implements SeqCarbonConsts {

	Object protocol;
	Object item;

	public SeqCarbonMvelCtx(Object protocol) {
		this.protocol = protocol;

	}

	public void setSingleItem(Object item) {
		this.item = item;
	}

	public Collection<String> getAttIDs() {
		ArrayList<String> ret = new ArrayList<String>();

		String id = Dust.access(MindAccess.Peek, "", item, XDC_id);

		Collection<Map<String, Object>> aDefs = Dust.access(MindAccess.Peek, "", protocol, "types", id.split(XDC_SEP_ID)[1], "attributes");

		for (Map<String, Object> ad : aDefs) {
			String aid = (String) ad.get(XDC_id);
			ret.add(aid);
		}

		Object payload = Dust.access(MindAccess.Peek, null, item, "payload");

		if (null != payload) {
			String plid = Dust.access(MindAccess.Peek, "", protocol, "types", id.split(XDC_SEP_ID)[1], "payload");
			String pl = Dust.access(MindAccess.Peek, null, item, plid);

			ret.add("-- " + pl + " --");

			aDefs = Dust.access(MindAccess.Peek, "", protocol, "types", pl, "attributes");
			for (Map<String, Object> ad : aDefs) {
				String aid = (String) ad.get(XDC_id);
				ret.add(aid);
			}
		}

		return ret;
	}

	public String getAttLabel(String attId) {
		return SeqCarbonUtils.camel2Label(attId);
	}

	public String getValueText(String attId) {
		Object ret = Dust.access(MindAccess.Peek, null, item, attId);
		if (null == ret) {
			ret = Dust.access(MindAccess.Peek, null, item, "payload", attId);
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
			}
		}

		return DustUtils.toString(ret);
	}

}
