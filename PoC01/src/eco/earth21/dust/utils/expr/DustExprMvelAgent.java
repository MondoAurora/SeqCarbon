package eco.earth21.dust.utils.expr;

import java.io.File;
import java.io.FileOutputStream;
import java.io.OutputStream;
import java.util.Collections;
import java.util.Map;
import java.util.TreeMap;

import org.mvel2.templates.CompiledTemplate;
import org.mvel2.templates.TemplateCompiler;
import org.mvel2.templates.TemplateRuntime;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts;
import eco.earth21.dust.utils.stream.DustStreamConsts;
import eco.earth21.dust.utils.stream.DustStreamJson;

public class DustExprMvelAgent extends DustConsts.GenAgent implements DustExprMvelConsts, DustStreamConsts {

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

//		if (chkDevFlags(XDC_devFlags_test)) {
//			test(new TreeMap<>());
//		}

		return super.agentInit(params);
	}

	@SuppressWarnings("unchecked")
	void test(Map<String, Object> call) throws Exception {

		String template = Dust.access(MindAccess.Peek, null, getConfig(), XDC_path);

		Map<String, Object> metaColl = new TreeMap<>();

		Map<String, String> m = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, getConfig(), XDC_meta);
		for (Map.Entry<String, String> me : m.entrySet()) {
			metaColl.put(me.getKey(), DustStreamJson.readJson(me.getValue()));
		}

		Map<String, Object> params = new TreeMap<>();
		Map<String, Object> item = (Map<String, Object>) call.get("item");
		params.put("item", item);

		item.put("id", "hmm");
		item.put("userEntity", "SeqCarbon");

		loadParams(params, metaColl, XDC_type);
		loadParams(params, metaColl, XDC_attributes);

		params.put(XDC_target, Dust.access(MindAccess.Peek, null, getConfig(), XDC_target));

		OutputStream os = Dust.access(MindAccess.Peek, null, call, XDC_targetStream);
		boolean local = null == os;

		if (local) {
			os = new FileOutputStream("test.html");
		}

		CompiledTemplate compiled = TemplateCompiler.compileTemplate(new File(template));
		TemplateRuntime.execute(compiled, (Map<String, Object>) params, os);

		if (local) {
			os.flush();
			os.close();
		}
	}

	public void loadParams(Map<String, Object> params, Map<String, Object> metaColl, String key) {
		String str = Dust.access(MindAccess.Peek, null, getConfig(), key);
		String[] ref = str.split(XDC_SEP_ID);
		Object md = metaColl.get(ref[0]);
		Object mv = Dust.access(MindAccess.Peek, null, md, (Object[]) ref[1].split("/"));
		params.put(key, mv);
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		test(params);
		return null;
	}

}
