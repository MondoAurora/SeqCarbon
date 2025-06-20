package eco.earth21.seqcarbon.poc01;

import java.io.OutputStream;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

import javax.servlet.http.HttpServletResponse;

import org.w3c.dom.Comment;
import org.w3c.dom.Document;
import org.w3c.dom.Element;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.stream.DustStreamXml;

@SuppressWarnings({ "rawtypes", "unchecked" })
public class SeqCarbonXbrlAgent extends GenAgent implements SeqCarbonConsts {

	SeqCarbonAgent seqCarbon;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		String str;

		str = Dust.access(MindAccess.Peek, ".", params, SQC_seqCarbon);

		seqCarbon = Dust.getAgent(str);

		return MindStatus.Accept;
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		String c = Dust.access(MindAccess.Peek, "", params, XDC_command);
		String eid = c.replace('/', ':');

		if (!SQC_Type_Footprint.equals(SeqCarbonUtils.getType(eid))) {
			return MindStatus.Reject;
		}

		Map<String, Object> footprint = seqCarbon.getItem(eid);

		if (null == footprint) {
			seqCarbon.fpCalc.recalc(DustUtils.getPrefix(eid, XDC_SEP_ID));
			footprint = seqCarbon.getItem(eid);
		}

		String str;
		Map<String, String> m;
		Map def;

		def = Dust.access(MindAccess.Peek, null, seqCarbon.mainProtocol, SQC_CMD_xbrl);

		Map<String, String> idSchemes = Dust.access(MindAccess.Peek, null, def, "idSchemes");

		String taxonomy = Dust.access(MindAccess.Peek, null, def, "default");
		def = Dust.access(MindAccess.Peek, null, def, "standards", taxonomy);

		Collection<String> idPref = Dust.access(MindAccess.Peek, null, def, "idPref");
		Map<String, Map> indConv = Dust.access(MindAccess.Peek, null, def, SQC_indicators);
		Map<String, Map> unitConv = Dust.access(MindAccess.Peek, null, def, "units");

		Map<String, Object> entity = seqCarbon.getItem(Dust.access(MindAccess.Peek, null, DustUtils.getPrefix(eid, ":") + ":Entity:0", XDC_target));
		Map<String, Object> target = seqCarbon.getItem(Dust.access(MindAccess.Peek, null, footprint, XDC_target));
		Map<String, Map> indicators = Dust.access(MindAccess.Peek, null, footprint, SQC_indicators);

		m = Dust.access(MindAccess.Peek, null, entity, "extId");

		Map<String, String> eRef = new TreeMap();

		for (String id : idPref) {
			str = m.get(id);
			if (null != str) {
				eRef.put(XDC_id, idSchemes.get(id));
				eRef.put(XDC_value, str);
				break;
			}
		}

		eRef.put(SQC_startJob, getDate(target, SQC_startJob));
		eRef.put(SQC_endJob, getDate(target, SQC_endJob));


		String nsXbrli = Dust.access(MindAccess.Peek, null, def, "nsXbrli") + ":";
		String nsXbrldi = Dust.access(MindAccess.Peek, null, def, "nsXbrldi") + ":";
		
		
		Document doc = DustStreamXml.createDoc();
		Element rootElement = doc.createElement(nsXbrli + "xbrl");
		doc.appendChild(rootElement);

		m = Dust.access(MindAccess.Peek, null, def, "namespaces");

		for (Map.Entry<String, String> ne : m.entrySet()) {
			rootElement.setAttribute("xmlns:" + ne.getKey(), ne.getValue());
		}

		Comment comment = doc.createComment("VSME Scope3 instance of " + eid + " - Created by SeqCarbon v1.0, " + DustUtils.strTime());
		rootElement.appendChild(comment);

		m = Dust.access(MindAccess.Peek, null, def, "schemaRefs");
		str = Dust.access(MindAccess.Peek, null, m, "tag");
		Collection<Map<String, String>> sr = Dust.access(MindAccess.Peek, null, m, "refs");

		for (Map<String, String> ref : sr) {
			Element e = doc.createElement(str);
			rootElement.appendChild(e);
			for (Map.Entry<String, String> re : ref.entrySet()) {
				e.setAttribute(re.getKey(), re.getValue());
			}
		}

		Map<String, String> units = new TreeMap<String, String>();
		ItemCreator<String> uc = new ItemCreator<String>() {
			@Override
			public String create(Object key, Object... hints) {
				Element e = doc.createElement(nsXbrli + "unit");
				rootElement.appendChild(e);
				String id = "Unit-" + (units.size() + 1);
				e.setAttribute("id", id);

				Map<String, String> cfg = unitConv.get(key);
				Element e2 = doc.createElement(nsXbrli + cfg.get("tag"));
				e2.setTextContent(cfg.get(XDC_value));
				e.appendChild(e2);

				return id;
			}
		};

		for (Map.Entry<String, Map> ie : indicators.entrySet()) {
			Map data = ie.getValue();
			DustUtils.safeGet(units, data.get(XDC_unit), uc);
		}

		Map<String, String> contexts = new TreeMap<String, String>();
		ItemCreator<String> cc = new ItemCreator<String>() {
			@Override
			public String create(Object key, Object... hints) {
				Element e = doc.createElement(nsXbrli + "context");
				rootElement.appendChild(e);
				String id = "Ctx-" + (contexts.size() + 1);
				e.setAttribute("id", id);

				Element e2 = doc.createElement(nsXbrli + "entity");
				e.appendChild(e2);

				Element e3 = doc.createElement(nsXbrli + "identifier");
				e2.appendChild(e3);
				e3.setAttribute("scheme", eRef.get(XDC_id));
				e3.setTextContent(eRef.get(XDC_value));

				e2 = doc.createElement(nsXbrli + "period");
				e.appendChild(e2);

				e3 = doc.createElement(nsXbrli + "startDate");
				e3.setTextContent(eRef.get(SQC_startJob));
				e2.appendChild(e3);
				e3 = doc.createElement(nsXbrli + "endDate");
				e3.setTextContent(eRef.get(SQC_endJob));
				e2.appendChild(e3);
				
				Map<String, String> conv = (Map) hints[0];
				String dim = conv.get("dim");
				if ( null != dim ) {
					e2 = doc.createElement(nsXbrli + "scenario");
					e.appendChild(e2);

					e3 = doc.createElement(nsXbrldi + conv.get("tag"));
					e2.appendChild(e3);
					e3.setAttribute("dimension", dim);
					e3.setTextContent(conv.get(XDC_name));

				}

				return id;
			}
		};

		String key = DustUtils.buildKey(eRef, "_", null, SQC_startJob, SQC_endJob);
		Collection<Map<String, String>> facts = new ArrayList();

		for (Map.Entry<String, Map> ie : indicators.entrySet()) {
			Map conv = indConv.get(ie.getKey());

			if (null != conv) {
				String ck = DustUtils.sbAppend(null, "_", false, key, DustUtils.buildKey(conv, "_", null, "dim", "name")).toString();

				Map data = ie.getValue();

				Map<String, String> f = new TreeMap();
				f.put(XDC_id, (String) conv.get(XDC_id));
				f.put(XDC_value, DustUtils.toString(data.get(XDC_value)));
				f.put(XDC_unit, DustUtils.safeGet(units, data.get(XDC_unit), uc));
				f.put("ctx", DustUtils.safeGet(contexts, ck, cc, conv));

				facts.add(f);
			}
		}

		int i = 0;
		for (Map<String, String> f : facts) {
			Element e = doc.createElement(f.get(XDC_id));
			rootElement.appendChild(e);
			e.setAttribute("contextRef", f.get("ctx"));
			e.setAttribute("unitRef", f.get(XDC_unit));
			e.setAttribute("decimals", "0");
			e.setAttribute("id", DustUtils.toString(++i));
			e.setTextContent(f.get(XDC_value));
		}

		OutputStream os = Dust.access(MindAccess.Peek, null, params, XDC_targetStream);
		((HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE)).setContentType(MEDIATYPE_UTF8_XML);

		DustStreamXml.saveDoc(doc, os, 2);

		return MindStatus.Accept;
	}

	public String getDate(Map<String, Object> target, String from) {
		String str = Dust.access(MindAccess.Peek, null, target, from);
		Map<String, Object> i = seqCarbon.getItem(str);
		str = Dust.access(MindAccess.Peek, null, i, XDC_date);
		return DustUtils.getPrefix(str, "T");
	}

}
