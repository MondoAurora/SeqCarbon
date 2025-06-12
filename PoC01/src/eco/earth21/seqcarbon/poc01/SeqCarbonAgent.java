package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.io.IOException;
import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import javax.servlet.http.HttpServletResponse;

import org.mvel2.templates.CompiledTemplate;
import org.mvel2.templates.TemplateCompiler;
import org.mvel2.templates.TemplateRuntime;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtilsFile;
import eco.earth21.dust.utils.DustUtilsFile.FileProcessor;
import eco.earth21.dust.utils.stream.DustStreamJson;

//@SuppressWarnings({ "unchecked", "rawtypes" })
public class SeqCarbonAgent extends GenAgent implements SeqCarbonConsts {

	File dirEntities;
	Map<String, Map<String, Object>> entityCatalog;
	Map<String, Collection<Map<String, Object>>> entityItems;

	Map<String, Map<String, Object>> protocols;
	Map<String, String> activeProtocols;
	Map<String, Object> mainProtocol;
	Map<String, CompiledTemplate> templates;
	Map<String, File> templateFiles;

	SeqCarbonFootprintCalculator fpCalc = new SeqCarbonFootprintCalculator(this);

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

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
		File dirProtocols = new File(str);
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
		templates = new TreeMap<>();

		for (Map.Entry<String, String> te : t.entrySet()) {
			String tkey = te.getKey();
			String[] tName = te.getValue().split(XDC_SEP_ID);
			Map<String, Object> pDef = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, protocols, tName[0]);

			File f = new File(dirProtocols, DustUtils.sbAppend(null, File.separator, false, pDef.get(XDC_path), CFG_templates, tName[1]).toString());
			CompiledTemplate compiled = TemplateCompiler.compileTemplate(f);

			templateFiles.put(tkey, f);
			templates.put(tkey, compiled);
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
		String c = (String) Dust.access(MindAccess.Peek, "", params, XDC_command);
		String[] cmd = c.split("/");

//		Map<String, Object> entity = (cmd.length > 1) ? entities.get(cmd[1]) : null;
		Collection<Map<String, Object>> items = (cmd.length > 1) ? entityItems.get(cmd[1]) : entityCatalog.values();

		Collection<Map<String, Object>> match = new ArrayList<>();
		Map<String, Object> item = null;

		String type = DustUtils.safeGet(cmd, null, 2);
		String eid = (cmd.length > 3) ? c.substring(c.indexOf("/") + 1).replace('/', ':') : null;

		switch (cmd[0]) {
		case XDC_CMD_GEN_LOAD:
			loadStore();
			break;
		case XDC_CMD_GEN_REFRESH:
			fpCalc.recalc(cmd[1]);
			break;
		case XDC_CMD_GEN_list:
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
			break;
		case XDC_CMD_GEN_get:
			for (Map<String, Object> i : items) {
				String id = (String) i.get(XDC_id);

				if (DustUtils.isEqual(id, eid)) {
					item = i;
					break;
				}
			}

			break;
		}

		if (null != item) {
			CompiledTemplate compiled;
//			compiled = templates.get(CFG_propertySheet);

			File f = templateFiles.get(CFG_propertySheet);
			compiled = TemplateCompiler.compileTemplate(f);

			Map<String, Object> vars = new TreeMap<>();

			SeqCarbonMvelCtx ctx = new SeqCarbonMvelCtx(this);
			ctx.setSingleItem(item, items);

			vars.put("Ctx", ctx);

			OutputStream os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);
			((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_UTF8_HTML);

			TemplateRuntime.execute(compiled, (Map<String, Object>) vars, os);

		} else if (!match.isEmpty()) {
			OutputStream os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);

			((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_JSON);
			DustStreamJson.writeJson(os, match);
		}

		return MindStatus.Accept;
	}

//	void calcProductFootprint(String entity) {
//		Collection<Map<String, Object>> items = entityItems.get(entity);
//
//		Collection<Map<String, Object>> jobs = new ArrayList<>();
//		Map<String, Map<String, Object>> products = new TreeMap<>();
//		Map<String, Collection<Map<String, Object>>> jobInfo = new TreeMap<>();
//		Map<String, Map<String, Object>> footprint = new TreeMap<>();
//
//		Set<String> footprintReady = new TreeSet<>();
//
//		Map<String, Collection<String>> jobDependency = new TreeMap<>();
//
//		for (Map<String, Object> i : items) {
//			String id = Dust.access(MindAccess.Peek, null, i, XDC_id);
//			String type = SeqCarbonUtils.getType(id);
//			String target = Dust.access(MindAccess.Peek, null, i, XDC_target);
//
//			switch (type) {
//			case SQC_JobAsset:
//			case SQC_JobMaterial:
//				DustUtils.safeGet(jobInfo, target, ARRAY_CREATOR).add(i);
//				break;
//			case SQC_Job:
//				String jt = Dust.access(MindAccess.Peek, null, i, "jobType");
//				jobDependency.put(jt, Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, mainProtocol, "types", jt, "footprint"));
//				jobs.add(i);
//				break;
//			case SQC_Product:
//				products.put(id, i);
//				break;
//			case SQC_Footprint:
//				footprint.put(target, i);
//				break;
//			}
//		}
//
//		Map<String, Map<String, Object>> infoTable = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, mainProtocol, "infoTables");
//
//		for (Map<String, Object> job : jobs) {
//			Map<String, Object> fp = footprint.get(job.get(XDC_id));
//
//			calcJobFootprint(infoTable, job, fp);
//		}
//
////		for (boolean changed = true; changed;) {
//		for (Iterator<Map<String, Object>> iJob = jobs.iterator(); iJob.hasNext();) {
//			Map<String, Object> job = iJob.next();
//			Map<String, Object> pl = (Map<String, Object>) job.get("payload");
//			String jt = Dust.access(MindAccess.Peek, null, job, "jobType");
//			Collection<String> depList = jobDependency.get(jt);
//
//			boolean canCalc = true;
//
//			for (String dep : depList) {
//				Object ref = job.get(dep);
//				if (null == ref) {
//					ref = pl.get(dep);
//				}
//				if (null == ref) {
//					continue;
//				}
//				if (ref instanceof Collection) {
//					for (Object r : (Collection) ref) {
//						if (!footprintReady.contains(r)) {
//							canCalc = false;
//						}
//					}
//				} else if (!footprintReady.contains(ref)) {
//					canCalc = false;
//				}
//			}
//
//			if (canCalc) {
//
//			}
//		}
////		}
//	}

//	public void calcJobFootprint(Map<String, Map<String, Object>> infoTable, Map<String, Object> job, Map<String, Object> fp) {
//		for (String infoField : infoTable.keySet()) {
//			Map<String, Map<String, Object>> iv = (Map) job.getOrDefault(infoField, Collections.EMPTY_MAP);
//
//			for (Map.Entry<String, Map<String, Object>> ive : iv.entrySet()) {
//				Map<String, Object> ivv = ive.getValue();
//				Map<String, Map<String, Map<String, Object>>> tv = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, infoTable, infoField, ive.getKey());
//
//				Double amount = (Double) ivv.getOrDefault("value", 0.0);
//
//				for (Map.Entry<String, Map<String, Map<String, Object>>> tve : tv.entrySet()) {
//					String eType = tve.getKey();
//					Map<String, Object> eFactor = Dust.access(MindAccess.Peek, 1.0, tve.getValue(), ivv.get("unit"));
//
//					Double multiplier = (Double) eFactor.getOrDefault("value", 0.0);
//
//					Double eVal = amount * multiplier;
//
//					Map<String, Object> indicators = DustUtils.safeGet(fp, "indicators", MAP_CREATOR);
//					Map<String, Object> ei = DustUtils.safeGet(indicators, eType, MAP_CREATOR);
//
//					ei.put("unit", eFactor.get("unit"));
//					ei.put("value", eVal);
//				}
//			}
//		}
//	}

	public synchronized Map<String, Object> getFootprint(String entity, Object itemId) {
		Map<String, Object> fp = null;
		Collection<Map<String, Object>> items = entityItems.get(entity);

		for (Map<String, Object> i : items) {
			if (SQC_Footprint.equals(SeqCarbonUtils.getType(i))) {
				if (itemId.equals(i.get(XDC_target))) {
					fp = i;
					break;
				}
			}
		}

		if (null == fp) {
			fp = createItem(entity, SQC_Footprint);

			fp.put(XDC_target, itemId);
			fp.put("protocols", activeProtocols);
		}

		return fp;
	}

	public synchronized Map<String, Object> createItem(String entity, String type) {
		Collection<Map<String, Object>> items = entityItems.get(entity);
		Map<String, Object> iEntity = null;

		String iKey = DustUtils.sbAppend(null, XDC_SEP_ID, false, entity, SQC_Entity, "0").toString();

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

}
