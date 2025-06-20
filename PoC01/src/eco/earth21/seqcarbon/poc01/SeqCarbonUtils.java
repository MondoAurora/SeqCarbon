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

@SuppressWarnings({ "rawtypes", "unchecked" })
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
	
	public static void mergeAmount(Map<String, Map> item, Map<String, Object> amount) {
		Object u = amount.get(XDC_unit);
		double v = (Double) amount.get(XDC_value);
		
		mergeAmount(item, SQC_amount, u, v);
	}
	
	public static void mergeAmount(Map<String, Map> target, String k, Object u, double v) {
		Map tm = target.get(k);
		if (null == tm) {
			tm = new TreeMap();
			tm.put(XDC_unit, u);
			tm.put(XDC_value, v);
			target.put(k, tm);
		} else {
			Object tu = tm.get(XDC_unit);
			double tv = (double) tm.get(XDC_value);

			if (!DustUtils.isEqual(tu, u)) {
				Dust.log(EventLevel.Warning, "Should convert unit from", u, "to", tm);
			}

			tm.put(XDC_value, tv + v);
		}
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

}
