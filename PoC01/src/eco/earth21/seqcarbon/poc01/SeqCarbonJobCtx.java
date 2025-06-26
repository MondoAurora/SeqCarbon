package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.Random;

import eco.earth21.dust.Dust;

public class SeqCarbonJobCtx implements SeqCarbonConsts {
	SeqCarbonAgent seqCarbon;
	private String entityId;

	Map<String, Object> data = new HashMap<>();
	
	Random rnd = new Random(System.currentTimeMillis());

	public SeqCarbonJobCtx(SeqCarbonAgent seqCarbon, String entityId) {
		this.seqCarbon = seqCarbon;
		this.entityId = entityId;

		data.put("Ctx", this);
	}

	public void log(Object... objects) {
		Dust.log(EventLevel.Trace, objects);
	}

	public Collection<Map<String, Object>> getAtts(String typeId) {
		return seqCarbon.getAttDefs(typeId, null);
	}

	public Object get(Object defVal, Object root, Object... path) {
		return Dust.access(MindAccess.Peek, defVal, root, path);
	}

	public Object set(Object val, Object root, Object... path) {
		return Dust.access(MindAccess.Set, val, root, path);
	}

	public Object getRnd(Object attDef) {
		Object ret = null;

		String vt = Dust.access(MindAccess.Peek, XDC_string, attDef, XDC_type);

		switch (vt) {
		case XDC_real:
			ArrayList<Double> range = Dust.access(MindAccess.Peek, XDC_string, attDef, XDC_genRange);
			ret = rnd.nextDouble(range.get(0), range.get(1));
			break;
		}

		return ret;
	}

	public Map<String, Object> createItem(String itemType) {
		Map<String, Object> i = seqCarbon.createItem(entityId, itemType);

		i.put(XDC_target, Dust.access(MindAccess.Peek, null, data, XDC_target, XDC_id));
		i.put(SQC_startJob, Dust.access(MindAccess.Peek, null, data, SQC_job, XDC_id));

		return i;
	}

}