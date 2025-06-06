package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.io.OutputStream;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import javax.servlet.http.HttpServletResponse;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.DustConsts.MindAccess;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtilsFile;
import eco.earth21.dust.utils.DustUtilsFile.FileProcessor;
import eco.earth21.dust.utils.stream.DustStreamJson;

@SuppressWarnings("unchecked")
public class SeqCarbonAgent extends GenAgent implements SeqCarbonConsts {

	File dirEntities;
	Map<String, Object> entityCatalog;
	Map<String, Map<String, Object>> entities;

	Map<String, Map<String, Object>> protocols;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		String str;

		str = Dust.access(MindAccess.Peek, ".", params, SQC_CFG_entities);
		dirEntities = new File(str);

		entityCatalog = SeqCarbonUtils.readJson(new File(dirEntities, SQC_FN_ENTITYCATALOG), SQC_CFGTYPE_ENTITYCATALOG);
		entityCatalog = new TreeMap<String, Object>(entityCatalog);
		
		entities = new TreeMap<>();
		for (String eid : entityCatalog.keySet() ) {
			readEntity(eid);
		}

		Map<String, String> ap = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, params, CFG_protocols);
		Map<String, String> activeProtocols = new TreeMap<String, String>();
		for ( Map.Entry<String, String> ape : ap.entrySet() ) {
			activeProtocols.put(ape.getValue(), ape.getKey());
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

					String p = f.getCanonicalPath().substring(ppl+1);
					p = DustUtils.cutPostfix(p, "/");

					protocols.put(p, pDef);
					
					String apName = activeProtocols.get(p);
					if ( null != apName ) {
						protocols.put(apName, pDef);
					}
				} catch (Throwable e) {
					DustException.swallow(e);
				}
				return true;
			}
		};
		
		DustUtilsFile.procRecursive(dirProtocols, protLoader, new DustUtilsFile.ExtFilter(XDC_FEXT_JSON));

		return MindStatus.Accept;
	}

	public void readEntity(String eid) throws Exception {
		File f = new File(dirEntities, eid + File.separatorChar + eid + XDC_FEXT_JSON);
		
		if ( f.isFile() ) {
			entities.put(eid, SeqCarbonUtils.readJson(f, SQC_CFGTYPE_ENTITY));
		}
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		String[] cmd = ((String)Dust.access(MindAccess.Peek, "", params, XDC_command)).split("/");
		
		Map<String, Object> entity = entities.get(cmd[1]);
		Collection<Map<String, Object>> items = (Collection<Map<String, Object>>) entity.get(SQC_activeItems);
		
		Collection<Map<String, Object>> match = new ArrayList<>();
		
		String type = DustUtils.safeGet(cmd, null, 2);
		
		switch ( cmd[0] ) {
		case XDC_CMD_GEN_list:
			for ( Map<String, Object> i : items ) {
				String id = (String) i.get(XDC_id);
				
				if (!DustUtils.isEmpty(id)) {
					if ( ( null == type ) || DustUtils.isEqual(type, id.split(XDC_SEP_ID)[1]) ) {
						match.add(i);
					}
				}
			}
			break;
		}
		
		if ( !match.isEmpty() ) {
			OutputStream os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);
			
			((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_JSON);
			DustStreamJson.writeJson(os, match);
		}

		return MindStatus.Accept;
	}

}
