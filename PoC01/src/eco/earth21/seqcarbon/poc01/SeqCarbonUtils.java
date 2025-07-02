package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;
import java.util.regex.Pattern;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.stream.DustStreamJson;

//@SuppressWarnings({ "rawtypes" })
@SuppressWarnings({ "rawtypes", "unchecked" })
public class SeqCarbonUtils implements SeqCarbonConsts {

	public static String getType(Object item) {
		String id = Dust.access(MindAccess.Peek, "", item, XDC_id);
		return id.split(XDC_SEP_ID)[1];
	}

	public static String getTypeFromId(String id) {
		return (null == id) ? null : id.split(XDC_SEP_ID)[1];
	}

	public static <RetType> RetType getValue(Object item, String key) {
		return getValue(item, key, null);
	}

	public static <RetType> RetType getValue(Object item, String key, RetType defVal) {
		RetType ret = Dust.access(MindAccess.Peek, null, item, key);
		if (null == ret) {
			ret = Dust.access(MindAccess.Peek, null, item, XDC_payload, key);
		}

		return (null == ret) ? defVal : ret;
	}

	public static boolean mergeAmount(Map<String, Double> item, Map<String, Double> amount, double ratio) {
		for (Map.Entry<String, Double> ae : amount.entrySet()) {
			if (mergeAmount(item, ae.getKey(),  ae.getValue() * ratio)) {
				return true;
			}
		}

		return false;
	}

	public static boolean mergeAmount(Map<String, Double> target, String u, double v) {
		Double tv = target.get(u);

		if (null == tv) {
			if (target.isEmpty()) {
				target.put(u, v);
			} else {
				Dust.log(EventLevel.Warning, "Should convert unit from", u, "to", target);
				return false;
			}
		} else {
			target.put(u, tv + v);		
		}

		return true;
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

		if (!(boolean) Dust.access(MindAccess.Check, type, meta, XDC_type)) {
			DustException.wrap(null, "invalid meta type in configuration", f.getCanonicalPath(), meta, "Expected", type);
		}

		return Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, full, XDC_data);
	}

	public static Map clone(Map map) {
		return DustStreamJson.cloneWithJson(map);
	}

	public static boolean clone(Map source, Map target, String key) {
		return clone(source, target, key, key);
	}

	public static boolean clone(Map source, Map target, String keySource, String keyTarget) {
		return DustStreamJson.cloneWithJson(source, target, keySource, keyTarget);
	}

	private static Pattern PT_ID = Pattern.compile("\\w+:\\w+:\\d+");
	
	public static boolean isRef(String str) {
		return PT_ID.matcher(str).matches();
	}

	public static void applyRatio(Map map, double ratio) {
		for ( Object key : map.keySet().toArray() ) {
			Object val = map.get(key);
			
			if ( val instanceof Map ) {
				applyRatio((Map) val, ratio);
			} else if (val instanceof Double ) {
				val = ((Double) val) * ratio;
				map.put(key, val);
			}
		}
	}
}
