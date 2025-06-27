package eco.earth21.dust;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.util.Map;

public interface DustConsts {

	public enum EventLevel {
		Exception, Error, Warning, Info, Trace, Debug, Context
	};

	enum MindCollType {
		One, Set, Arr, Map
	};

	enum MindAccess {
		Check, Peek, Get(true), Set(true), Insert(true), Delete, Reset;

		public final boolean creator;

		private MindAccess() {
			creator = false;
		}

		private MindAccess(boolean c) {
			creator = c;
		}
	};

	enum MindStatus {
		Waiting, Processing, Reject(true, false), Pass, Read, ReadAccept, Accept(true, true), Error(true, false);

		public final boolean done;
		public final boolean ok;

		private MindStatus() {
			this(false, true);
		}

		private MindStatus(boolean done, boolean ok) {
			this.done = done;
			this.ok = ok;
		}
	};

	String XDC_author = "author";
	String XDC_version = "version";

//	String XDC_user = "user";

	String XDC_command = "command";
	String XDC_target = "target";
	String XDC_auth = "auth";
	
	String XDC_DISPATCH = "dispatch";
	String XDC_PREFIX = "prefix";
	String XDC_agents = "agents";
	String XDC_init = "init";
	String XDC_check = "check";
	String XDC_action = "action";
	
	String XDC_id = "id";
	String XDC_name = "name";
	String XDC_alias = "alias";
	String XDC_template = "template";
	String XDC_path = "path";
	String XDC_uri = "uri";
	String XDC_meta = "meta";
	String XDC_data = "data";
	String XDC_type = "type";
	String XDC_size = "size";

	String XDC_collType = "collType";
	String XDC_one = "one";
	String XDC_arr = "arr";
	String XDC_set = "set";
	String XDC_map = "map";

	String XDC_string = "string";
	String XDC_real = "real";
	
	String XDC_genRange = "genRange";
	

	String XDC_attributes = "attributes";
	String XDC_members = "members";
	String XDC_index = "index";
	String XDC_item = "item";

	String XDC_payload = "payload";
	String XDC_value = "value";
	String XDC_unit = "unit";
	String XDC_from = "from";
	String XDC_to = "to";
	String XDC_date = "date";

	String XDC_root = "root";
	String XDC_node = "node";
	String XDC_toStrFlds = "toStrFlds";
	String XDC_sort = "sort";
	

	String XDC_update = "update";
	String XDC_flags = "flags";
	String XDC_unique = "unique";

	String XDC_devFlags = "devFlags";
	String XDC_devFlags_test = "test";

	String XDC_CMD_GEN_list = "list";
	String XDC_CMD_GEN_get = "get";
	String XDC_CMD_GEN_check = "check";
	String XDC_CMD_GEN_SAVE = "save";
	String XDC_CMD_GEN_LOAD = "load";
	String XDC_CMD_GEN_REFRESH = "refresh";
	String XDC_CMD_GEN_import = "import";
	String XDC_CMD_GEN_execute = "execute";

	String XDC_CMD_GEN_begin = "begin";
	String XDC_CMD_GEN_process = "process";
	String XDC_CMD_GEN_end = "end";

	String XDC_CMD_GEN_STOP = "stop";
	String XDC_CMD_GEN_info = "info";
	String XDC_CMD_GEN_DELETE = "delete";
	String XDC_CMD_GEN_TEST01 = "test01";
	String XDC_CMD_GEN_TEST02 = "test02";

	public abstract class GenAgent {
		private Map<String, Object> config;

		protected Map<String, Object> getConfig() {
			return config;
		}

		public boolean chkDevFlags(String flag) {
			return Dust.access(MindAccess.Check, flag, config, XDC_devFlags);
		}

		MindStatus agentInitProt(Map<String, Object> params) throws Exception {
			this.config = params;
			return agentInit(params);
		}

		protected MindStatus agentInit(Map<String, Object> params) throws Exception {
			return MindStatus.Pass;
		}

		public MindStatus agentBegin(Map<String, Object> params) throws Exception {
			return MindStatus.Pass;
		}

		public abstract MindStatus agentProcess(Map<String, Object> params) throws Exception;

		public MindStatus agentEnd(Map<String, Object> params) throws Exception {
			return MindStatus.Pass;
		}

		protected MindStatus agentRelease(Map<String, Object> params) throws Exception {
			return MindStatus.Pass;
		}

		MindStatus agentReleaseProt(Map<String, Object> params) throws Exception {
			return agentRelease(params);
		}
	}

	String XDC_SEP_FILE = "_";
	String XDC_SEP_PATH = ".";
	String XDC_SEP_ID = ":";
	String XDC_SEP_ITEMID = "#";

	String XDC_CHARSET_UTF8 = StandardCharsets.UTF_8.name();// "UTF-8";
	String XDC_FMT_TIMESTAMP = "yyyy-MM-dd'T'HH_mm_ss";
	String XDC_FMT_DATE = "yyyy-MM-dd";

	String XDC_FEXT_ZIP = ".zip";
	String XDC_FEXT_LOG = ".log";
	String XDC_FEXT_JSON = ".json";
	String XDC_FEXT_CSV = ".csv";
	String XDC_FEXT_XML = ".xml";
	String XDC_FEXT_XHTML = ".xhtml";
	String XDC_FEXT_HTML = ".html";
	String XDC_FEXT_XBRL = ".xbrl";
	String XDC_FEXT_SCHEMA = ".xsd";

	String XDC_URL_PSEP = "://";
	String XDC_URL_UP = "../";
	String XDC_URL_HERE = "./";
	String XDC_PATH_UP = ".." + File.separator;

	String XDC_FNAME_CONFIG = "DustConfig.json";

	String XDC_CFGTOKEN_env = "env";

	String XDC_CFGTOKEN_javaClass = "javaClass";

	String XDC_FLAG_ADMIN = "admin";

	int KEY_ADD = -1;
	int KEY_SIZE = -2;

}
