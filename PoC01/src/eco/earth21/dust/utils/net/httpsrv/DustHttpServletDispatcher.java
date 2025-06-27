package eco.earth21.dust.utils.net.httpsrv;

import java.io.IOException;
import java.util.Collection;
import java.util.Collections;
import java.util.Enumeration;
import java.util.Map;
import java.util.TreeMap;

import javax.servlet.ServletException;
import javax.servlet.ServletOutputStream;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.net.DustNetConsts;
import eco.earth21.dust.utils.net.DustNetUtils;
import eco.earth21.dust.utils.stream.DustStreamConsts;

class DustHttpServletDispatcher extends HttpServlet implements DustNetConsts, DustStreamConsts {
	private static final long serialVersionUID = 1L;

	private final Collection<Object> agents;

	String fallback;

	public DustHttpServletDispatcher(Map<String, Object> params) {
		this.agents = Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, params, XDC_DISPATCH);
		this.fallback = Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, params, "fallback");
	}

	@Override
	protected void service(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
		long ts = System.currentTimeMillis();
		Throwable exception = null;
		String pathInfo = request.getPathInfo();
		if (pathInfo.startsWith("/")) {
			pathInfo = pathInfo.substring(1);
		}

		try {
			Object target = null;
			String cmd = null;

			for (Object agent : agents) {
				String p = Dust.access(MindAccess.Peek, "@@@", agent, XDC_PREFIX);

				if (pathInfo.startsWith(p)) {
					target = agent;
					cmd = pathInfo.substring(p.length() + 1);
					break;
				}
			}

			if (null == target) {
//				response.setStatus(HttpServletResponse.SC_NOT_IMPLEMENTED);
				response.sendRedirect(fallback);
				return;
			}

			Map<String, Object> call = new TreeMap<String, Object>();

			Dust.access(MindAccess.Set, cmd, call, XDC_command);
			Dust.access(MindAccess.Set, request, call, NET_ATT_SRVCALL_REQUEST);
			Dust.access(MindAccess.Set, response, call, NET_ATT_SRVCALL_RESPONSE);

			Dust.access(MindAccess.Set, request.getMethod(), call, NET_ATT_SRVCALL_METHOD);
			Dust.access(MindAccess.Set, pathInfo, call, NET_ATT_SRVCALL_PATHINFO);

			Enumeration<String> ee;
			String n = null;

			for (ee = request.getAttributeNames(); ee.hasMoreElements();) {
				n = ee.nextElement();
				optAdd(call, NET_ATT_SRVCALL_ATTRIBUTES, n, request.getAttribute(n));
			}

			for (ee = request.getParameterNames(); ee.hasMoreElements();) {
				n = ee.nextElement();
				optAdd(call, NET_ATT_SRVCALL_PAYLOAD, n, request.getParameter(n));
			}

			for (ee = request.getHeaderNames(); ee.hasMoreElements();) {
				n = ee.nextElement();
				optAdd(call, NET_ATT_SRVCALL_HEADERS, n, request.getHeader(n));
			}

			String ostreamName = Dust.access(MindAccess.Peek, null, target, XDC_targetStream);
			ServletOutputStream sos = null;
			if (!DustUtils.isEmpty(ostreamName)) {
				call.put(ostreamName, sos = response.getOutputStream());
			}

			String payloadName = Dust.access(MindAccess.Peek, null, target, NET_ATT_payloadName);
			if (!DustUtils.isEmpty(payloadName)) {
				call.put(payloadName, call.getOrDefault(NET_ATT_SRVCALL_PAYLOAD, new TreeMap<String, Object>()));
			}

			String auth = Dust.access(MindAccess.Peek, null, target, XDC_auth);

			if (!DustUtils.isEmpty(auth)) {
				GenAgent aa = Dust.getAgent(auth);
				
				call.put(XDC_auth, XDC_CMD_GEN_check);
				
				if ( aa.agentProcess(call) != MindStatus.Pass ) {
					return;
				}
			}

			GenAgent agent = Dust.getAgent(Dust.access(MindAccess.Peek, "@@@", target, XDC_target));

			MindStatus s;

			synchronized (agent) {
				s = agent.agentProcess(call);
			}

			int status = Dust.access(MindAccess.Peek, DustNetUtils.statusToRespCode(s), call, NET_ATT_SRVCALL_STATUS);

			if (s == MindStatus.Pass) {
				response.sendRedirect(fallback);
				return;
			}

			if (null != sos) {
				sos.flush();
				sos.close();
			}

			response.setStatus(status);
		} catch (Throwable t) {
			exception = t;
		} finally {
			Dust.log(null, "Http request: " + pathInfo, "Process time: " + (System.currentTimeMillis() - ts) + " msec",
					(null == exception) ? "Success" : "error: " + exception);
		}

		if (null != exception) {
			response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
		}
	}

	private void optAdd(Map<String, Object> call, Object kind, String name, Object val) {
		Dust.access(MindAccess.Set, val, call, kind, name);
	}
}