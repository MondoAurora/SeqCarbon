package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.stream.DustStreamJson;

public class SeqCarbonUtils implements SeqCarbonConsts {

	public static String getType(Object item) {
		String id = Dust.access(MindAccess.Peek, "", item, XDC_id);
		return id.split(XDC_SEP_ID)[1];
	}

	public static String getTypeFromId(String id) {
		return id.split(XDC_SEP_ID)[1];
	}
	
	public static <RetType> RetType getValue(Object item, String key) {
		return getValue(item, key, null);
	}
	
	public static <RetType> RetType getValue(Object item, String key, RetType defVal) {
		RetType ret = Dust.access(MindAccess.Peek, null, item, key);
		if ( null == ret ) {
			ret = Dust.access(MindAccess.Peek, null, item, XDC_payload, key);
		}
		
		return (null == ret) ? defVal : ret;
	}

	public static void writeJson(File f, String type, Object data) throws Exception {
		Map<String, Object> full = new HashMap<String, Object>();
		
		Map<String, Object> meta = new TreeMap<String, Object>();
		meta.put(XDC_type, type);
		meta.put(XDC_author, SQC_META_author);
		meta.put(XDC_version, SQC_META_version);
		meta.put(XDC_date, DustUtils.strTime());
		
		full.put(XDC_meta, meta);
		full.put(XDC_data, data);

		DustStreamJson.writeJson(f, full);
	}

	public static <RetType> RetType readJson(File f, String type) throws Exception {
		Map<String, Object> full = DustStreamJson.readJson(f);
		
		Map<String, Object> meta = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, full, XDC_meta);
		
		if ( !(boolean) Dust.access(MindAccess.Check, type, meta, XDC_type) ) {
			DustException.wrap(null, "invalid meta type in configuration", f.getCanonicalPath(), meta, "Expected", type);
		}
		
		return Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, full, XDC_data);
	}
	
	public static String camel2Label(String str) {
		if (DustUtils.isEmpty(str)) {
			return "";
		}

		StringBuilder sb = new StringBuilder();
		boolean upBefore = true;
		boolean toUpper = true;

		for (int i = 0; i < str.length(); ++i) {
			char c = str.charAt(i);

			if (Character.isUpperCase(c)) {
				if (!upBefore) {
					sb.append(" ");
					upBefore = true;
				}
			} else if (c == '_') {
				sb.append("::");
				toUpper = true;
				continue;
			} else {
				upBefore = false;
			}

			if (toUpper) {
				c = Character.toUpperCase(c);
				toUpper = false;
			}

			sb.append(c);
		}

		return sb.toString();
	}

}
