package eco.earth21.dust;

import java.io.PrintStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtilsConsts;
import eco.earth21.dust.utils.stream.DustStreamJson;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class Dust implements DustConsts, DustUtilsConsts {

	private static PrintStream LOG_STREAM = System.out;
	private static EventLevel LOG_LIMIT_ABOVE = EventLevel.Context;
	private static Object[] LOG_CONTEXT_PENDING = null;

	protected final static Map<String, Object> APP_CONFIG = new TreeMap<>();
	protected final static ArrayList<String> APP_ARGS = new ArrayList<>();

	private static final Map<String, GenAgent> AGENTS = new TreeMap<>();

	public static void main(String[] args) {
		try {
			for (Map.Entry<String, String> e : System.getenv().entrySet()) {
				addConfig(e.getKey(), e.getValue());
			}

			Properties props = System.getProperties();
			Set<Object> pks = new TreeSet<>(Collections.reverseOrder());
			pks.addAll(props.keySet());
			for (Object k : pks) {
				String pk = DustUtils.toString(k);
				addConfig(pk, props.getProperty(pk));
			}

			for (String a : args) {
				if (a.startsWith("-")) {
					String name = a.substring(1);
					Object val = true;

					int sep = name.indexOf("=");
					if (-1 != sep) {
						val = name.substring(sep + 1);
						name = name.substring(0, sep);
					}

					addConfig(name, val);
				} else {
					APP_ARGS.add(a);
				}
			}

			String cfgFile = access(MindAccess.Get, XDC_FNAME_CONFIG, APP_CONFIG, XDC_CFGTOKEN_env, "cfg");

			Map cfgData = DustStreamJson.readJson(cfgFile);

			if (null != cfgData) {
				APP_CONFIG.putAll(cfgData);
			}
			
			Collection<String> initAgents = Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, APP_CONFIG, XDC_init);
			
			for ( String agentId : initAgents ) {
				getAgent(agentId);
			}

		} catch (Throwable t) {
			Dust.log(EventLevel.Exception, t);
		}

		LOG_STREAM.println("**********************");
		LOG_STREAM.println("*                    *");
		LOG_STREAM.println("*   Main Complete    *");
		LOG_STREAM.println("*                    *");
		LOG_STREAM.println("**********************");
	}

	static void addConfig(String key, Object val) {
		Object[] path = key.split("\\.");
		access(MindAccess.Set, val, APP_CONFIG, path);
//		DustUtils.simpleSet(APP_CONFIG, val, path);
	}

	public static void setLogStream(PrintStream ps) {
		LOG_STREAM = (null == ps) ? System.out : ps;
	}

	public static void log(EventLevel level, Object... params) {
		if (EventLevel.Context == level) {
			LOG_CONTEXT_PENDING = params;
		} else {
			if (null == level) {
				level = EventLevel.Trace;
			}
			if (0 > level.compareTo(LOG_LIMIT_ABOVE)) {
				if (null != LOG_CONTEXT_PENDING) {
					System.out.println();
					handleLogDefault(LOG_STREAM, EventLevel.Context, LOG_CONTEXT_PENDING);
					LOG_CONTEXT_PENDING = null;
				}
				handleLogDefault(LOG_STREAM, level, params);
			}
		}
	}

	private static void handleLogDefault(PrintStream target, EventLevel level, Object... params) {
		StringBuilder sb = DustUtils.sbAppend(null, ", ", false, params);
		target.println(DustUtils.strTime() + " " + level + " " + DustUtils.toString(sb));
		target.flush();
	}

	public static synchronized <RetType extends GenAgent> RetType getAgent(String agentId) {
		GenAgent agent = AGENTS.get(agentId);

		if (null == agent) {
			Map cfg = access(MindAccess.Peek, null, APP_CONFIG, XDC_agents, agentId);

			ItemCreator<GenAgent> agentCreator = new ItemCreator<GenAgent>() {
				@Override
				public GenAgent create(Object key, Object... hints) {
					try {
						GenAgent ob = (GenAgent) Class.forName((String) cfg.get(XDC_CFGTOKEN_javaClass)).getConstructor().newInstance();

						if (ob instanceof GenAgent) {
							((GenAgent) ob).agentInitProt(cfg);
						}

						return ob;
					} catch (Exception e) {
						return DustException.wrap(e, "getAgent", agentId, cfg);
					}
				}
			};

			agent = access(MindAccess.Get, agentCreator, AGENTS, agentId);
		}

		return (RetType) agent;
	}

	public static <RetType> RetType access(MindAccess cmd, Object val, Object root, Object... path) {
		Object ret = null;

		Object curr = root;
		Object prev = null;
		Object lastKey = null;
		MindCollType collType = MindCollType.One;

		if (cmd.creator && (val instanceof Enum)) {
			val = ((Enum) val).name();
		}

		for (Object p : path) {
			if (curr instanceof Enum) {
				curr = ((Enum) curr).name();
			}

			if (null == curr) {
				if (cmd.creator) {
					curr = (p instanceof Integer) ? new ArrayList() : new HashMap();

					switch (collType) {
					case Arr:
						DustUtils.safeArrPut((ArrayList) prev, (Integer) lastKey, curr, false);
						break;
					case Map:
						((Map) prev).put(lastKey, curr);
						break;
					case One:
						break;
					case Set:
						((Set) prev).add(curr);
						break;
					}
				} else {
					break;
				}
			}

			collType = DustUtils.getCollType(curr);
			prev = curr;
			lastKey = p;

			switch (collType) {
			case Arr:
				ArrayList al = (ArrayList) curr;
				Integer idx = (Integer) p;

				if ((KEY_SIZE == idx)) {
					curr = al.size();
				} else if ((KEY_ADD == idx) || (idx >= al.size())) {
					curr = null;
				} else {
					curr = al.get(idx);
				}
				break;
			case Map:
				curr = DustUtils.isEqual(KEY_SIZE, p) ? ((Map) curr).size() : ((Map) curr).get(p);
				break;
			case One:
				break;
			case Set:
				curr = null;
				break;
			}
		}

		boolean doSet = false;

		switch (cmd) {
		case Check:
			switch (DustUtils.getCollType(curr)) {
			case Arr:
			case Set:
				ret = ((Collection)curr).contains(val);
				break;
			default:
				ret = DustUtils.isEqual(val, curr);
				break;
			}
			break;
		case Delete:
			break;
		case Get:
			if (null == curr) {
				if (val instanceof ItemCreator) {
					val = ((ItemCreator) val).create(lastKey, path);
					doSet = true;
				}
			}
			ret = (null == curr) ? val : curr;
			break;
		case Insert:
			doSet = true;
			break;
		case Peek:
			ret = (null == curr) ? val : curr;
			break;
		case Reset:
			if (curr instanceof Map) {
				((Map) curr).clear();
			} else if (curr instanceof Collection) {
				((Collection) curr).clear();
			}
			break;
		case Set:
			doSet = !DustUtils.isEqual(curr, val);
			ret = curr;
			break;
		}

		if (doSet) {
			if ((null != lastKey) ) {
				switch (collType) {
				case Arr:
					DustUtils.safeArrPut((ArrayList) prev, (Integer) lastKey, val, (cmd != MindAccess.Insert));
					break;
				case Map:
					((Map) prev).put(lastKey, val);
					break;
				case One:
					break;
				case Set:
					((Set) prev).add(val);
					break;
				}
			}
		}

		return (RetType) ret;
	}

}
