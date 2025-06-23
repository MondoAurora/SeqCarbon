package eco.earth21.dust.utils;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustUtils implements DustUtilsConsts {

	public static boolean isEmpty(String str) {
		return (null == str) || str.isEmpty();
	}

	public static boolean isArr(Object[] a) {
		return (null != a) && (a.length > 0);
	}

	public static boolean isEqual(Object o1, Object o2) {
		return (null == o1) ? (null == o2) : (null != o2) && o1.equals(o2);
	}

	public static String getCommonPrefix(String a, String b) {
		if (isEmpty(a)) {
			return b;
		} else if (isEmpty(b)) {
			return a;
		} else {
			int minLength = Math.min(a.length(), b.length());
			for (int i = 0; i < minLength; i++) {
				if (a.charAt(i) != b.charAt(i)) {
					return a.substring(0, i);
				}
			}
			return a.substring(0, minLength);
		}
	}

	public static int safeCompare(Object v1, Object v2) {
		return (null == v1) ? (null == v2) ? 0 : 1 : (null == v2) ? 1 : ((Comparable) v1).compareTo(v2);
	};

	public static <KeyType> Map optCopyFields(Map from, Map to, KeyType... keys) {
		if (null == to) {
			to = new HashMap();
		} else {
			to.clear();
		}

		for (KeyType k : keys) {
			Object val = from.get(k);
			if (null != val) {
				to.put(k, val);
			}
		}

		return to;
	}

	public static String toString(Object ob) {
		return toString(ob, ", ");
	}

	public static String toString(Object ob, String sep) {
		if (null == ob) {
			return "";
		} else if (ob.getClass().isArray()) {
			StringBuilder sb = null;
			for (Object oo : (Object[]) ob) {
				sb = sbAppend(sb, sep, false, oo);
			}
			return (null == sb) ? "" : sb.toString();
		} else {
			return ob.toString();
		}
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
	public static StringBuilder sbAppend(StringBuilder sb, Object sep, boolean strict, Object... objects) {
		for (Object ob : objects) {
			String str = toString(ob);

			if (strict || (0 < str.length())) {
				if (null == sb) {
					sb = new StringBuilder(str);
				} else {
					sb.append(sep);
					sb.append(str);
				}
			}
		}

		return sb;
	}

	public static <RetType> RetType safeGet(Object map, Object key, ItemCreator<RetType> creator, Object... hints) {
		synchronized (map) {

			RetType ret = ((Map<Object, RetType>) map).get(key);
			if ((null == ret) && (null != creator)) {
				ret = creator.create(key, hints);
				((Map<Object, RetType>) map).put(key, ret);
			}
			return ret;
		}
	}

	public static void ensureArrSize(ArrayList arr, int idx) {
		for (int i = arr.size(); i <= idx; ++i) {
			arr.add(null);
		}
	}

	public static int safeArrPut(ArrayList arr, int index, Object value, boolean overwrite) {
		int idx;
		int s = arr.size();

		if (KEY_ADD == index) {
			idx = s;
			arr.add(value);
		} else {
			if (index < s) {
				if (overwrite) {
					arr.set(index, value);
				} else {
					arr.add(index, value);
				}
			} else {
				ensureArrSize(arr, index);
				arr.set(index, value);
			}
			idx = index;
		}

		return idx;
	}

	public static MindCollType getCollType(Object coll) {
		MindCollType ret = (null == coll) ? MindCollType.One
				: (coll instanceof ArrayList) ? MindCollType.Arr
						: (coll instanceof Map) ? MindCollType.Map : (coll instanceof Set) ? MindCollType.Set : MindCollType.One;

		return ret;
	}

	public static String getPostfix(String strSrc, String pfSep) {
		if (isEmpty(strSrc)) {
			return "";
		}
		int sep = strSrc.lastIndexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(sep + pfSep.length());
	}

	public static String cutPostfix(String strSrc, String pfSep) {
		if (isEmpty(strSrc)) {
			return "";
		}
		int sep = strSrc.lastIndexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(0, sep);
	}

	public static String getPrefix(String strSrc, String pfSep) {
		if (isEmpty(strSrc)) {
			return "";
		}
		int sep = strSrc.indexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(0, sep);
	}

	public static String replacePostfix(String strSrc, String pfSep, String postfix) {
		if (isEmpty(strSrc)) {
			return "";
		}
		int sep = strSrc.lastIndexOf(pfSep);
		return (-1 == sep) ? strSrc : strSrc.substring(0, sep + pfSep.length()) + postfix;
	}

	private static SimpleDateFormat sdfTime = new SimpleDateFormat(XDC_FMT_TIMESTAMP);
	private static SimpleDateFormat sdfDate = new SimpleDateFormat(XDC_FMT_DATE);

	public static String strTime(Date d) {
		synchronized (sdfTime) {
			return sdfTime.format(d);
		}
	}

	public static String strTime() {
		return strTime(new Date());
	}

	public static String strDate(Date d) {
		synchronized (sdfDate) {
			return sdfDate.format(d);
		}
	}

	public static String strDate() {
		return strDate(new Date());
	}

	public static String getHash2(String str, String sep) {
		int hash = str.hashCode();

		int mask = 255;
		int h1 = hash & mask;
		int h2 = (hash >> 8) & mask;

		return String.format("%02x%s%02x", h1, sep, h2);
	}

	public static Map ensureMap(Map target, boolean clear) {
		if (null == target) {
			target = new HashMap<String, Object>();
		} else if (clear) {
			target.clear();
		}

		return target;
	}

	public static Map<String, Object> setParams(Object... params) {
		return setParamMap(null, params);
	}

	public static Map<String, Object> setParamMap(Map target, Object... params) {
		target = ensureMap(target, true);

		for (int i = 0; i < params.length;) {
			target.put((String) params[i++], params[i++]);
		}

		return target;
	}

	public static String optCleanUrl(String url) {
		int psp = url.indexOf(XDC_URL_PSEP) + XDC_URL_PSEP.length();
		String rr = url.substring(psp);
		if (rr.contains("//")) {
			url = url.substring(0, psp) + rr.replaceAll("/+", "/");
		}

		return url;
	}

	public static String optExtendRef(String refPath, String currPath) {
		String realRef = refPath;

		if (!realRef.contains(XDC_URL_PSEP)) {
			if (realRef.startsWith(XDC_URL_HERE)) {
				realRef = currPath + realRef.substring(1);
			} else if (realRef.startsWith(XDC_URL_UP)) {
				do {
					currPath = DustUtils.cutPostfix(currPath, "/");
					realRef = realRef.substring(XDC_URL_UP.length());
				} while (realRef.startsWith(XDC_URL_UP));

				realRef = currPath + "/" + realRef;
			} else {
				realRef = currPath + "/" + realRef;
			}
		}

		return optCleanUrl(realRef);
	}

	public static String buildKey(Map from, String sep, String missing, Object... keys) {
		StringBuilder sb = null;

		for (Object k : keys) {
			sb = sbAppend(sb, sep, true, from.getOrDefault(k, missing));
		}

		return sb.toString();
	}

	public static boolean optAdd(Collection target, Collection coll) {
		boolean ret = false;

		for (Object o : coll) {
			ret |= optAdd(target, o);
		}

		return ret;
	}

	public static boolean optAdd(Collection target, Object o) {
		if (target.contains(o)) {
			return false;
		} else {
			target.add(o);
			return true;
		}
	}

	public static <RetType> RetType safeGet(RetType[] arr, RetType def, int idx) {
		return ((null != arr) && (0 <= idx) && (idx < arr.length)) ? arr[idx] : def;
	}

	public static boolean findRec(Object item, Object where) {
		if (where instanceof Map) {
			if (findRec(item, (Map) where)) {
				return true;
			}
		} else if (where instanceof Collection) {
			if (findRec(item, (Collection) where)) {
				return true;
			}
		} else {
			return DustUtils.isEqual(where, item);
		}

		return false;
	}

	public static boolean findRec(Object item, Collection coll) {
		for (Object o : coll) {
			if (findRec(item, o)) {
				return true;
			}
		}
		return false;
	}

	public static boolean findRec(Object item, Map map) {
		for (Object o : map.values()) {
			if (findRec(item, o)) {
				return true;
			}
		}

		return false;
	}

	public static long getNext(Map map, String key) {
		long val = (long) map.getOrDefault(key, 0L);
		map.put(key, val + 1);
		return val;
	}
	
	public static class MapComparator implements Comparator<Map> {
		String[] sf;
		int sfl;
		int[] sgn;

		public MapComparator(String fieldList, Character sep) {
			this(fieldList.split(sep.toString()));
		}

		public MapComparator(String... fieldList) {
			sf = fieldList;
			sfl = sf.length;
			sgn = new int[sfl];

			for (int i = 0; i < sfl; ++i) {
				sf[i] = sf[i].trim();
				if ( sf[i].startsWith("-") ) {
					sf[i] = sf[i].substring(1);
					sgn[i] = -1;
				} else {
					sgn[i] = 1;
				}
			}
		}

		@Override
		public int compare(Map o1, Map o2) {
			int ret = 0;

			for (int i = 0; i < sfl; ++i) {
				ret = sgn[i] * DustUtils.safeCompare(o1.get(sf[i]), o2.get(sf[i]));
				if ( 0 != ret ) {
					return ret;
				}
			}

			return ret;
		}
	};
}
