package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.util.Collections;
import java.util.Map;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.stream.DustStreamJson;

public class SeqCarbonUtils implements SeqCarbonConsts {

	public static <RetType> RetType readJson(File f, String type, Object... path) throws Exception {
		Map<String, Object> full = DustStreamJson.readJson(f);
		
		Map<String, Object> meta = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, full, XDC_meta);
		
		if ( !(boolean) Dust.access(MindAccess.Check, type, meta, XDC_type) ) {
			DustException.wrap(null, "invalid meta type in configuration", f.getCanonicalPath(), meta, "Expected", type);
		}
		
		return Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, full, XDC_data);
	}
}
