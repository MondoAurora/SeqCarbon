package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.Stack;
import java.util.TreeMap;
import java.util.TreeSet;

import javax.servlet.http.HttpServletResponse;

import org.mvel2.templates.TemplateRuntime;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtilsFile;
import eco.earth21.dust.utils.DustUtilsFile.FileProcessor;
import eco.earth21.dust.utils.aaa.DustAaaConsts;
import eco.earth21.dust.utils.net.DustNetUtils;
import eco.earth21.dust.utils.stream.DustStreamCsv;
import eco.earth21.dust.utils.stream.DustStreamJson;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class SeqCarbonAgent extends GenAgent implements SeqCarbonConsts, DustAaaConsts {

	File dirEntities;
	Map<String, Map<String, Object>> entityCatalog;
	Map<String, List<Map<String, Object>>> entityItems;

	File dirProtocols;
	Map<String, Map<String, Object>> protocols;
	Map<String, String> activeProtocols;
	Map<String, Object> mainProtocol;
//	Map<String, CompiledTemplate> templates;
	Map<String, File> templateFiles;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		DustUtilsFile.ensureDir("temp");

		loadStore();

		return MindStatus.Accept;
	}

	public void loadStore() throws Exception, IOException {
		Map<String, Object> params = getConfig();
		String str;

		str = Dust.access(MindAccess.Peek, ".", params, SQC_CFG_entities);
		dirEntities = new File(str);

		entityCatalog = SeqCarbonUtils.readJson(new File(dirEntities, SQC_FN_ENTITYCATALOG), SQC_CFGTYPE_ENTITYCATALOG);
		entityCatalog = new TreeMap<>(entityCatalog);

		entityItems = new TreeMap<>();
		for (Map.Entry<String, Map<String, Object>> ee : entityCatalog.entrySet()) {
			String eid = ee.getKey();
			readEntity(eid);
			ee.getValue().put("id", eid + ":Entity:0");
		}

		activeProtocols = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, params, CFG_protocols);
		Map<String, String> apRev = new TreeMap<String, String>();
		for (Map.Entry<String, String> ape : activeProtocols.entrySet()) {
			apRev.put(ape.getValue(), ape.getKey());
		}

		str = Dust.access(MindAccess.Peek, ".", params, CFG_protocolRoot);
		dirProtocols = new File(str);
		int ppl = dirProtocols.getCanonicalPath().length();

		protocols = new TreeMap<>();

		DustUtilsFile.FileProcessor protLoader = new FileProcessor() {

			@Override
			public boolean processFile(File f) {
				try {
					Map<String, Object> pDef = SeqCarbonUtils.readJson(f, SQC_CFGTYPE_PROTOCOL);

					String p = f.getCanonicalPath().substring(ppl + 1);
					p = DustUtils.cutPostfix(p, "/");

					protocols.put(p, pDef);
					pDef.put(XDC_path, p);

					String apName = apRev.get(p);
					if (null != apName) {
						protocols.put(apName, pDef);
					}
				} catch (Throwable e) {
					DustException.swallow(e);
				}
				return true;
			}
		};

		DustUtilsFile.procRecursive(dirProtocols, protLoader, new DustUtilsFile.ExtFilter(XDC_FEXT_JSON));

		str = Dust.access(MindAccess.Peek, "", params, CFG_mainProtocol);
		mainProtocol = protocols.get(str);

		Map<String, String> t = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, params, CFG_templates);
		templateFiles = new TreeMap<>();
//		templates = new TreeMap<>();

		for (Map.Entry<String, String> te : t.entrySet()) {
			String tkey = te.getKey();
			String[] tName = te.getValue().split(XDC_SEP_ID);
			Map<String, Object> pDef = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, protocols, tName[0]);

			File f = new File(dirProtocols, DustUtils.sbAppend(null, File.separator, false, pDef.get(XDC_path), CFG_templates, tName[1]).toString());
//			CompiledTemplate compiled = TemplateCompiler.compileTemplate(f);

			templateFiles.put(tkey, f);
//			templates.put(tkey, compiled);
		}
	}

	public void readEntity(String eid) throws Exception {
		File f = new File(dirEntities, eid + File.separatorChar + eid + XDC_FEXT_JSON);

		if (f.isFile()) {
			entityItems.put(eid, SeqCarbonUtils.readJson(f, SQC_CFGTYPE_ENTITY));
		}
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		MindStatus ret = MindStatus.Accept;
		String c = (String) Dust.access(MindAccess.Peek, "", params, XDC_command);
		String[] cmd = c.split("/");

//		Map<String, Object> entity = (cmd.length > 1) ? entities.get(cmd[1]) : null;
		Collection<Map<String, Object>> items = (cmd.length > 1) ? entityItems.get(cmd[1]) : entityCatalog.values();

		Collection<Map<String, Object>> match = new ArrayList<>();
		Map<String, Object> item = null;

		String type = DustUtils.safeGet(cmd, null, 2);
		String eid = (cmd.length > 3) ? c.substring(c.indexOf("/") + 1).replace('/', ':') : null;

		File f;
		OutputStream os;

		if (null == items) {
			return MindStatus.Pass;
		}

		if (null != eid) {
			for (Map<String, Object> i : items) {
				String id = (String) i.get(XDC_id);

				if (DustUtils.isEqual(id, eid)) {
					item = i;
					break;
				}
			}
		}

		switch (cmd[0]) {
		case XDC_CMD_GEN_LOAD:
			loadStore();
			ret = MindStatus.Pass;
			break;
		case "json":
			for (Map<String, Object> i : items) {
				String id = (String) i.get(XDC_id);

				if (!DustUtils.isEmpty(id)) {
					if (null != eid) {
						if (DustUtils.isEqual(eid, id)) {
							match.add(i);
						}
					} else if ((null == type) || DustUtils.isEqual(type, id.split(XDC_SEP_ID)[1])) {
						match.add(i);
					}
				}
			}

			if (!match.isEmpty()) {
				os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);

				((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_JSON);
				DustStreamJson.writeJson(os, match);
			}

			break;
		case XDC_CMD_GEN_get:
			if (null != item) {
				f = templateFiles.get(CFG_propertySheet);
				String tmpl = DustUtilsFile.fileToString(f);

				Map<String, Object> vars = new TreeMap<>();
				String embedded = Dust.access(MindAccess.Peek, "false", params, "item", "embedded");

				SeqCarbonPropertySheetCtx ctx = new SeqCarbonPropertySheetCtx(this, Boolean.parseBoolean(embedded));
				ctx.setSingleItem(item, items);

				vars.put("Ctx", ctx);
				Map<String, Object> ud = Dust.access(MindAccess.Peek, null, DustNetUtils.getSessionData(params), "user");
				vars.put("User", (null == ud) ? "Guest" : ud.get("entity") + ":" + ud.get("user"));
				vars.put("Access", params.getOrDefault(DAC_access, DAC_accessPublicService));
				vars.put("Embedded", String.valueOf(embedded));

				os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);
				((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_UTF8_HTML);

				TemplateRuntime.eval(tmpl, vars, os);
			}

			break;
		case "graph":
			if (null != item) {
				if (!DustUtils.isEqual(SeqCarbonUtils.getType(item), SQC_Type_Product)) {
					ret = MindStatus.Reject;
				}

				Set<String> nodes = new TreeSet<String>();
				Set<String> edges = new TreeSet<String>();

				buildProductGraph(eid, nodes, edges);

				f = templateFiles.get(CFG_processGraph);
				String tmpl = DustUtilsFile.fileToString(f);

				Map<String, Object> vars = new TreeMap<>();

				vars.put("Nodes", nodes);
				vars.put("Edges", edges);
				vars.put("itemId", eid);

				Map<String, Object> ud = Dust.access(MindAccess.Peek, null, DustNetUtils.getSessionData(params), "user");
				vars.put("User", (null == ud) ? "Guest" : ud.get("entity") + ":" + ud.get("user"));
				vars.put("Access", params.getOrDefault(DAC_access, DAC_accessPublicService));

				os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);
				((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_UTF8_HTML);

				TemplateRuntime.eval(tmpl, vars, os);

			}
			break;
		case "csv":
			Map<String, Map<String, Double>> fp = Dust.access(MindAccess.Peek, null, item, SQC_footprintTotal);
			Collection<String> csvFields = Dust.access(MindAccess.Peek, null, getConfig(), "csv");
			if (null != fp) {
				String myUrl = DustNetUtils.getUrl(params, false);
				myUrl = DustUtils.getPrefix(myUrl, "/csv/") + "/get/";

				String fn = ((String) item.get(XDC_id)).replace(":", "_") + ".csv";
				DustNetUtils.setHeader(params, "Content-Disposition", "attachment; filename=" + fn);
				String cType = MEDIATYPE_UTF8_CSV + "; filename=" + fn;

				os = DustNetUtils.getOutStream(params, XDC_targetStream, cType);
				try (PrintWriter pw = new PrintWriter(os)) {
					pw.println("Field;Value;Unit");

					for (String cf : csvFields) {
						String[] cfe = cf.split("=");
						String k = cfe[1];
						String val;
						if (k.startsWith("_")) {
							k = k.substring(1);
							val = myUrl + ((String) item.get(k)).replace(":", "/");
						} else {
							val = DustStreamCsv.csvOptEscape(DustUtils.toString(item.get(k)), ";");
						}
						pw.print(cfe[0]);
						pw.print(";");
						pw.print(val);
						pw.print(";");
						pw.println();
					}

					for (Map.Entry<String, Map<String, Double>> fpv : fp.entrySet()) {
						for (Map.Entry<String, Double> fpe : fpv.getValue().entrySet()) {
							pw.print(fpv.getKey());
							pw.print(";");
							pw.print(fpe.getValue());
							pw.print(";");
							pw.print(fpe.getKey());
							pw.println();
						}
					}

					pw.flush();
				}
			}

			break;
		}

		return ret;
	}

	public Map<String, Object> getItem(String itemId) {
		String entity = DustUtils.getPrefix(itemId, ":");
		Collection<Map<String, Object>> items = entityItems.getOrDefault(entity, Collections.EMPTY_LIST);

		for (Map<String, Object> i : items) {
			if (DustUtils.isEqual(itemId, i.get(XDC_id))) {
				return i;
			}
		}

		return null;
	}

	public Map<String, Object> getAttDef(Object attId, Object typeId) {
		Object protocol = mainProtocol; // later, use prefixes

		Map<String, Object> attDef = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, protocol, "attributes", attId);
		Map<String, Object> ret = new TreeMap<String, Object>(attDef);

		if (null != typeId) {
			Collection<Map<String, Object>> aDefs = Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, protocol, "types", typeId, "attributes");

			for (Map<String, Object> ad : aDefs) {
				if (attId.equals(ad.get(XDC_id))) {
					ret.putAll(ad);
					return ret;
				}
			}
		}

		return ret;
	}

	public Collection<Map<String, Object>> getAttDefs(String typeId, Object item) {
		Object protocol = mainProtocol; // later, use prefixes
		ArrayList<Map<String, Object>> ret = new ArrayList<Map<String, Object>>();

		collectAttsFromType(typeId, ret, null);

		if (null != item) {
			Object payload = Dust.access(MindAccess.Peek, null, item, "payload");

			if (null != payload) {
				String plid = Dust.access(MindAccess.Peek, "", protocol, "types", typeId, "payload");
				String plv = Dust.access(MindAccess.Peek, "", item, plid);
				String[] pls = plv.split("/");

				for (String pl : pls) {
					collectAttsFromType(pl, ret, "-- " + pl + " --");
				}
			}
		}

		return ret;
	}

	public Map<String, Object> getProtocol(Object typeId) {
		String[] tt = ((String) typeId).split("\\|");
		Map<String, Object> protocol;

		if (1 == tt.length) {
			protocol = mainProtocol;
		} else {
			protocol = protocols.get(tt[0]);
			typeId = tt[1];
		}

		return protocol;
	}

	public Map<String, Object> getTypeDef(Object typeId) {
		return Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, getProtocol(typeId), "types", DustUtils.getPostfix((String) typeId, "|"));
	}

	public Map<String, Object> getAttDef(Object attId) {
		return Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, getProtocol(attId), "attributes", DustUtils.getPostfix((String) attId, "|"));
	}

	public void collectAttsFromType(String typeId, ArrayList<Map<String, Object>> ret, String delimitText) {
		Object type = getTypeDef(typeId);

		int sepPos = typeId.indexOf("|");
		String prefix = (-1 == sepPos) ? "" : typeId.substring(0, sepPos + 1);

		Collection<Map<String, Object>> aDefs = Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, type, "attributes");

		for (Map<String, Object> ad : aDefs) {
			Map<String, Object> attDef = getAttDef(prefix + ad.get(XDC_id));
			Map<String, Object> retDef = new TreeMap<>(attDef);
			retDef.putAll(ad);

			if ((null != delimitText) && !ret.isEmpty()) {
				Map<String, Object> m = new HashMap<>();
				m.put(XDC_id, delimitText);
				ret.add(m);
				delimitText = null;
			}

			ret.add(retDef);
		}
	}

	public synchronized Map<String, Object> getCalcInfo(Object itemId, String type, boolean createMissing) {
		Map<String, Object> fp = null;
		String entity = DustUtils.getPrefix((String) itemId, XDC_SEP_ID);
		Collection<Map<String, Object>> items = entityItems.get(entity);

		if (null == items) {
			return null;
		}

		for (Map<String, Object> i : items) {
			if (type.equals(SeqCarbonUtils.getType(i))) {
				if (itemId.equals(i.get(XDC_target))) {
					fp = i;
					break;
				}
			}
		}

		if ((null == fp) && createMissing) {
			fp = createItem(entity, type);

			fp.put(XDC_target, itemId);

			if (SQC_Type_Footprint.equals(type)) {
				fp.put("protocols", activeProtocols);
			}
		}

		return fp;
	}

	public synchronized Map<String, Object> createItem(String entity, String type) {
		Collection<Map<String, Object>> items = entityItems.get(entity);
		Map<String, Object> iEntity = null;

		String iKey = DustUtils.sbAppend(null, XDC_SEP_ID, false, entity, SQC_Type_Entity, "0").toString();

		for (Map<String, Object> i : items) {
			if (iKey.equals(i.get(XDC_id))) {
				iEntity = i;
				break;
			}
		}

		Map<String, Object> iNew = new TreeMap<>();
		iKey = DustUtils.sbAppend(null, XDC_SEP_ID, false, entity, type, DustUtils.getNext(iEntity, "nextId")).toString();
		iNew.put(XDC_id, iKey);

		items.add(iNew);

		return iNew;
	}

	public Collection<Map<String, Object>> getEntityItems(String entityId, boolean createMissing) {
		if ( DustUtils.isEmpty(entityId)) {
			return null;
		}
		Collection<Map<String, Object>> ret = entityItems.get(entityId);

		if ((null == ret)) {
			if (createMissing) {
				ret = Collections.EMPTY_LIST;
			} else {
				ret = Collections.EMPTY_LIST;
			}
		}
		return ret;
	}

	public Map<String, Object> findByData(String entityId, String type, Map<String, Object> data, boolean createMissing) {

		Collection<Map<String, Object>> attDefs = getAttDefs(type, null);

		Object extIdAtt = null;
		Object extIdVal = null;
		String collType = "";

		for (Map<String, Object> ad : attDefs) {
			Object key = ad.get(XDC_id);
			Object plv = data.get(key);

			if (null != key) {
				boolean unique = Dust.access(MindAccess.Check, XDC_unique, ad, XDC_flags);
				if (unique) {
					extIdAtt = key;
					extIdVal = plv;
					collType = (String) ad.getOrDefault(XDC_collType, XDC_one);
					break;
				}
			}
		}

		if (null != extIdAtt) {
			for (Map<String, Object> item : getEntityItems(entityId, false)) {
				Object iv = item.get(extIdAtt);
				boolean match = false;

				if (null != iv) {
					switch (collType) {
					case XDC_arr:
					case XDC_set:
						for (Object v : ((Collection) iv)) {
							if (DustUtils.isEqual(extIdVal, v)) {
								match = true;
								break;
							}
						}
						break;
					case XDC_map:
						for (Map.Entry<Object, Object> e : ((Map<Object, Object>) iv).entrySet()) {
							String s = DustUtils.sbAppend(null, ":", true, e.getKey(), e.getValue()).toString();
							if (DustUtils.isEqual(extIdVal, s)) {
								match = true;
								break;
							}
						}
						break;
					case XDC_one:
						match = DustUtils.isEqual(extIdVal, iv);
						break;
					}
				}

				if (match) {
					return item;
				}
			}
		}

		if (createMissing) {
			return createItem(entityId, type);
		}

		return null;
	}

	public void redirectEntityRoot(Map<String, Object> params, String entityId, boolean toRoot, String postfix) throws IOException {
		HttpServletResponse response = Dust.access(MindAccess.Set, null, params, NET_ATT_SRVCALL_RESPONSE);
		String redirect = toRoot ? Dust.access(MindAccess.Peek, null, getEntityItems(entityId, false), 0, XDC_id) : entityId;

		if ((null != response) && (null != redirect)) {
			redirect = redirect.replace(':', '/');
			if (!DustUtils.isEmpty(postfix)) {
				redirect = redirect + postfix;
			}
			response.sendRedirect("/data/get/" + redirect);
		}
	}

	public String optGetJobAction(String jt) throws Exception {
		String action = Dust.access(MindAccess.Peek, null, getTypeDef(jt), XDC_action);

		if (null != action) {
			Map<String, Object> protocol = getProtocol(jt);
			String fName = DustUtils.sbAppend(null, File.separator, false, protocol.get(XDC_path), XDC_action, action).toString();
			File f = new File(dirProtocols, fName);
			return DustUtilsFile.fileToString(f);
		}

		return null;
	}

	public void buildProductGraph(String product, Set<String> nodes, Set<String> edges) {
		String eid = product.split(XDC_SEP_ID)[0];

		nodes.clear();
		edges.clear();
		Set<String> allEdges = new TreeSet<String>();

		for (Map<String, Object> i : getEntityItems(eid, false)) {
			if (SQC_Type_Product.equals(SeqCarbonUtils.getTypeFromId((String) i.get(XDC_target)))) {
				switch (SeqCarbonUtils.getType(i)) {
				case SQC_Type_Job:
					allEdges.add(DustUtils.buildKey(i, "-", "?", XDC_target, XDC_id));
					break;
				case SQC_Type_JobItem:
					allEdges.add(DustUtils.buildKey(i, "-", "?", XDC_target, SQC_job));
					break;
				}
			}
		}

		Set<String> newJob = new TreeSet<String>();
		Stack<String> newProd = new Stack<String>();
		newProd.add(product);
		String p;

		while (!newProd.isEmpty()) {
			p = newProd.pop();
			nodes.add(p);
			newJob.clear();

			for (String e : allEdges) {
				String[] l = e.split("-");
				if (DustUtils.isEqual(l[0], p)) {
					if (edges.add(e)) {
						newJob.add(l[1]);
						nodes.add(l[1]);
					}
				}
			}

			for (String e : allEdges) {
				String[] l = e.split("-");
				if (newJob.contains(l[1])) {
					p = l[0];
					if (!nodes.contains(p) && !newProd.contains(p)) {
						newProd.add(p);
					}
				}
			}
		}
	}

}
