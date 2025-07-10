package eco.earth21.seqcarbon.poc01;

import java.io.File;
import java.io.OutputStream;
import java.util.Collection;
import java.util.Map;
import java.util.TreeMap;

import org.mvel2.templates.TemplateRuntime;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtilsFile;
import eco.earth21.dust.utils.aaa.DustAaaAgent;
import eco.earth21.dust.utils.net.DustNetUtils;

@SuppressWarnings({ "unchecked" })
public class SeqCarbonAuth extends DustAaaAgent implements SeqCarbonConsts {

	SeqCarbonAgent seqCarbon;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		String str;

		str = Dust.access(MindAccess.Peek, ".", params, SQC_seqCarbon);

		seqCarbon = Dust.getAgent(str);

		return super.agentInit(params);
	}

	@Override
	public final MindStatus agentProcess(Map<String, Object> params) throws Exception {
		MindStatus ret = MindStatus.Accept;

		String c = Dust.access(MindAccess.Peek, "", params, XDC_command);
		String cmd = DustUtils.getPrefix(c, "/");

		String url = DustNetUtils.getUrl(params, false);
		Map<String, Object> sd;

		if ((Boolean) Dust.access(MindAccess.Check, DAC_cmd_check, params, XDC_auth)) {

			if (checkAccessNouser(params)) {
				return MindStatus.Pass;
			}

			sd = DustNetUtils.getSessionData(params);

			Object user = sd.get(DAC_user);

			String prefix = url.substring(0, url.length() - c.length() - 1);
			prefix = DustUtils.cutPostfix(prefix, "/") + "/auth/";

			if (null == user) {
				sd.put(XDC_path, url);
				DustNetUtils.redirect(params, prefix + DAC_cmd_login);
			} else {
				if (checkAccess(params, (Map<String, Object>) user)) {
					return MindStatus.Pass;
				} else {
					DustNetUtils.redirect(params, prefix + DAC_cmd_denied);
				}
			}
		} else {

			String tName = null;
			Map<String, Object> vars = new TreeMap<>();

			switch (cmd) {
			case DAC_cmd_login:
				sd = DustNetUtils.getSessionData(params);
				sd.put(DAC_retryMsg, null);
				url = (String) sd.get(XDC_path);

				if ("POST".equalsIgnoreCase((String) params.get(NET_ATT_SRVCALL_METHOD))) {
					Map<String, String> pl = (Map<String, String>) params.get("item");
					Object userInfo = Dust.access(MindAccess.Peek, null, seqCarbon.entityCatalog, pl.get("entity"), "users", pl.get("user"));

					if (null != userInfo) {
						if (checkPassword(userInfo, pl.get(DAC_password))) {
							pl.remove(DAC_password);
							pl.remove(XDC_path);
							sd.clear();
							sd.put(DAC_user, pl);
							if (DustUtils.isEmpty(url)) {

								url = "/data/get/" + pl.get("entity") + "/Entity/0";
							}
							DustNetUtils.redirect(params, url);
						}
					}

					sd.put(DAC_retryMsg, "Invalid user id or password");
				}

				tName = cmd;

				vars.put("atts", getConfig().get("userInput"));

				String reqUrl = (String) sd.getOrDefault(XDC_path, "");
				vars.put(XDC_path, reqUrl);

				Map<String, Object> item = new TreeMap<>();
				item.put("user", "test");
				item.put("password", "s3qCarbon");

				Map<String, String> entities = new TreeMap<String, String>();

				for (String eid : seqCarbon.entityCatalog.keySet()) {
					entities.put(eid, eid);
					if (reqUrl.contains(eid)) {
						item.put("entity", eid);
					}
				}
				vars.put("item", item);
				vars.put(DAC_retryMsg, sd.getOrDefault(DAC_retryMsg, ""));

				Dust.access(MindAccess.Set, entities.entrySet(), vars, "atts", 0, "options");

				break;

			case DAC_cmd_denied:
				tName = cmd;

				break;
			case DAC_cmd_logout:
				DustNetUtils.dropSession(params);
				DustNetUtils.redirect(params, "/");
				break;
			}

			if (null != tName) {
				File f = new File((String) getConfig().get(tName));
				String template = DustUtilsFile.fileToString(f);

				vars.put(SQC_CFG_entities, seqCarbon.entityCatalog.keySet());
				vars.put(XDC_path, DustNetUtils.getUrl(params, false));

				OutputStream os = DustNetUtils.getOutStream(params, XDC_targetStream, MEDIATYPE_UTF8_HTML);

				if (null != os) {
					TemplateRuntime.eval(template, vars, os);
				}
			}
		}
		return ret;

	}

	protected boolean checkAccessNouser(Map<String, Object> request) {
		String cmd = (String) request.get(XDC_command);
		String[] cc = cmd.split("/");

		String eTarget = (1 < cc.length) ? "json".equals(cc[0]) ? cc[1] : cc[cc.length - 3] : null;

		Map<String, Object> entity = Dust.access(MindAccess.Peek, null, seqCarbon.getEntityItems(eTarget, false), 0);

		if ((null != entity) && (boolean) Dust.access(MindAccess.Check, "public", entity, "auth", "state")) {
			request.put(DAC_access, DAC_accessPublicOrg);
			return true;
		}

		if (cc.length < 3) {
			return false;
		}

		Collection<String> pubTypes = (Collection<String>) getConfig().get(DAC_publicTypes);

		if (null != pubTypes) {
			String eType = "json".equals(cc[0]) ? cc[2] : cc[cc.length - 2];
			if (pubTypes.contains(eType)) {
				request.put(DAC_access, DAC_accessPublicData);
				return true;
			}
		}

		return false;
	}

	protected boolean checkAccess(Map<String, Object> request, Map<String, Object> user) {
		String ee = (String) user.get("entity");
		String cmd = (String) request.get(XDC_command);

		if ("load".equals(cmd)) {
			request.put(DAC_access, DAC_accessAdmin);
			return "SeqCarbon".equals(ee);
		}

		String pi = (String) request.get(NET_ATT_SRVCALL_PATHINFO);
		if (pi.startsWith("admin")) {
			request.put(DAC_access, DAC_accessAdmin);
			return "SeqCarbon".equals(ee);
		}

		String[] cc = cmd.split("/");
		String eTarget = "json".equals(cc[0]) ? cc[1] : cc[cc.length - 3];

		Map<String, Object> entity = Dust.access(MindAccess.Peek, null, seqCarbon.getEntityItems(eTarget, false), 0);

		if (null == entity) {
			return false;
		}

		if (DustUtils.isEqual(eTarget, ee)) {
			request.put(DAC_access, DAC_accessLocal);
			return true;
		}

		Collection<String> trusted = Dust.access(MindAccess.Peek, null, entity, "auth", "trusted");
		if (null != trusted) {
			String uid = user.get("entity") + ":" + user.get("user");
			if (trusted.contains(uid)) {
				request.put(DAC_access, DAC_accessTrusted);
				return true;
			}
		}

		int i = cmd.indexOf(eTarget);
		String eid = cmd.substring(i).replace("/", ":");

		for (Map<String, Object> item : seqCarbon.getEntityItems(ee, false)) {
			if (DustUtils.findRec(eid, item)) {
				request.put(DAC_access, DAC_accessOwner);
				return true;
			}
		}
		return false;
	}

}
