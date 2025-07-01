package eco.earth21.dust.utils.net.httpsrv;

import java.io.File;
import java.io.OutputStream;
import java.nio.file.Files;
import java.util.Collection;
import java.util.Collections;
import java.util.Map;

import javax.servlet.http.HttpServletResponse;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.net.DustNetConsts;
import eco.earth21.dust.utils.net.DustNetUtils;
import eco.earth21.dust.utils.stream.DustStreamConsts;

public class DustHttpAgentDirectFile extends GenAgent implements DustNetConsts, DustStreamConsts {

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		MindStatus ret = MindStatus.Accept;

		HttpServletResponse response = Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE);

		if (null != response) {
			File f = null;

			String reqPath = Dust.access(MindAccess.Peek, "", params, XDC_command);
			Map<String, String> alias = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, getConfig(), XDC_alias);
			String a = alias.get(reqPath);

			if (null == a) {
				String path = Dust.access(MindAccess.Peek, null, getConfig(), XDC_path);
				if (!DustUtils.isEmpty(path)) {
					File rootDir = new File(path);
					if (rootDir.isDirectory()) {
						f = new File(rootDir, reqPath);

						if (!f.getCanonicalPath().startsWith(rootDir.getCanonicalPath())) {
							return MindStatus.Reject;
						}
					}
				}
			} else {
				f = new File(a);
			}

			if ((null != f) && f.isFile()) {
				String ct = DustNetUtils.getContentType(f);
				if (DustUtils.isEmpty(ct)) {
					ct = MEDIATYPE_UTF8_TEXT;
				}

				OutputStream out = DustNetUtils.getOutStream(params, XDC_targetStream, ct);
				Files.copy(f.toPath(), out);
				out.flush();

			} else {
				Collection<String> agents = Dust.access(MindAccess.Peek, getConfig(), Collections.EMPTY_LIST, XDC_members);
				for (String agent : agents) {
					ret = Dust.getAgent(agent).agentProcess(params);
					if (ret.ok) {
						break;
					}
				}
			}
		}

		return ret;
	}
}