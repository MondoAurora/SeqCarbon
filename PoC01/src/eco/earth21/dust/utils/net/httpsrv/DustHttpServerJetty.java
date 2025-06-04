package eco.earth21.dust.utils.net.httpsrv;

import java.io.PrintWriter;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

import javax.servlet.http.HttpServletResponse;

import org.eclipse.jetty.server.HttpConfiguration;
import org.eclipse.jetty.server.HttpConnectionFactory;
import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.server.ServerConnector;
import org.eclipse.jetty.server.handler.HandlerList;
import org.eclipse.jetty.servlet.ServletContextHandler;
import org.eclipse.jetty.servlet.ServletHolder;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.net.DustNetConsts;

public class DustHttpServerJetty extends DustConsts.GenAgent implements DustNetConsts {

	private static final String[] COMMANDS = { XDC_CMD_GEN_STOP, XDC_CMD_GEN_info };

	Server jetty;
	HandlerList handlers;
	ServletContextHandler ctxHandler;

	Set<String> ownPrefixes = new HashSet<>();

//	@Override
//	public MindStatus agentExecAction(MindAction action) throws Exception {
//		switch ( action ) {
//		case Begin:
//			break;
//		case End:
//			break;
//		case Init:
//			init();
//			break;
//		case Process:
//			Commands cmd = Commands.info;
//
//			String str = Dust.access(MindContext.LocalCtx, MindAccess.Peek, null, NET_ATT_SRVCALL_PATHINFO);
//			if ( !DustUtils.isEmpty(str) ) {
//				try {
//					String sc = DustUtils.getPostfix(str, "/");
//					cmd = Commands.valueOf(sc);
//				} catch (Exception e) {
////					DustException.swallow(e);
//				}
//			}
//
//			process(cmd);
//
//			break;
//		case Release:
//			release();
//			break;
//		}
//
//		return MindStatus.Accept;
//	}

	@Override
	public MindStatus agentInit(Map<String, Object> params) throws Exception {
		if (null == jetty) {
			long port = Dust.access(MindAccess.Peek, 8080, params, NET_ATT_HOST_PORT);
			Collection<Object> dispatch = Dust.access(MindAccess.Peek, Collections.EMPTY_LIST, params, XDC_DISPATCH);

			jetty = new Server();
			handlers = new HandlerList();

			HttpConfiguration http = new HttpConfiguration();

			ServerConnector connector = new ServerConnector(jetty);
			connector.addConnectionFactory(new HttpConnectionFactory(http));
			connector.setPort((int) port);
			connector.setName("TEST");

			jetty.addConnector(connector);

			System.out.println("Connector: " + connector);

//			Long sslPort = Dust.access(MindContext.Self, MindAccess.Peek, null, NET_ATT_SSLINFO_PORT);
//
//			if ( null != sslPort ) {
//				HttpConfiguration https = new HttpConfiguration();
//				https.addCustomizer(new SecureRequestCustomizer());
//
//				SslContextFactory sslContextFactory = new SslContextFactory();
//
//				String str;
//				str = Dust.access(MindContext.Self, MindAccess.Peek, null, NET_ATT_SSLINFO_STOREPATH);
//				sslContextFactory.setKeyStorePath(ClassLoader.getSystemResource(str).toExternalForm());
//				str = Dust.access(MindContext.Self, MindAccess.Peek, null, NET_ATT_SSLINFO_STOREPASS);
//				sslContextFactory.setKeyStorePassword(str);
//				str = Dust.access(MindContext.Self, MindAccess.Peek, null, NET_ATT_SSLINFO_KEYMANAGERPASS);
//				sslContextFactory.setKeyManagerPassword(str);
//
//				ServerConnector sslConnector = new ServerConnector(jetty, new SslConnectionFactory(sslContextFactory, "http/1.1"), new HttpConnectionFactory(https));
//				sslConnector.setPort(sslPort.intValue());
//
//				jetty.addConnector(sslConnector);
//			}

			ctxHandler = new ServletContextHandler();
			ctxHandler.setContextPath("/*");
			handlers.addHandler(ctxHandler);

			ctxHandler.addServlet(new ServletHolder(new DustHttpServletDispatcher(dispatch)), "/*");

			jetty.setHandler(handlers);
			jetty.start();

			return MindStatus.Accept;
		} else {
			return MindStatus.Error;
		}
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		String cmd = Dust.access(MindAccess.Peek, "", params, XDC_command);
		switch (cmd) {
		case XDC_CMD_GEN_STOP:
			agentRelease(params);
			break;
		case XDC_CMD_GEN_info:
			HttpServletResponse response = Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE);

			if (null != response) {
				Properties pp = System.getProperties();

				StringBuilder sb = new StringBuilder(
						"<!doctype html>\n" + "<html lang=\"en\">\n" + "<head>\n<meta charset=\"utf-8\">\n<title>Hello World Server</title>\n</head>\n" + "<body>");

				sb.append("<h2>Server info</h2>");
				sb.append("<ul>");

				for (Object o : pp.keySet()) {
					String key = o.toString();
					sb.append("<li>" + key + ": " + pp.getProperty(key) + "</li>");
				}

				sb.append("</ul>");

				sb.append("<h2>Commands</h2>");
				sb.append("<ul>");
				for (String cc : COMMANDS) {
					sb.append("<li><a href=\"/admin/" + cc + "\">" + cc + "</a></li>");
				}
				sb.append("</ul>");

				response.setContentType(MEDIATYPE_UTF8_HTML);
				PrintWriter out = response.getWriter();

				out.println(sb.toString());
			}
			break;

		}

		return MindStatus.ReadAccept;
	}

	@Override
	public MindStatus agentRelease(Map<String, Object> params) throws Exception {
		release();

		return MindStatus.Accept;
	}

	private synchronized void release() throws Exception {
		if (null != jetty) {
			Server j = jetty;
			jetty = null;
			handlers = null;
			ctxHandler = null;

			new Thread() {
				@Override
				public void run() {
					try {
						Dust.log(EventLevel.Trace, "Shutting down Jetty server...");
						j.stop();
						Dust.log(EventLevel.Info, "Jetty server shutdown OK.");
					} catch (Exception ex) {
						DustException.wrap(ex, "Failed to stop Jetty");
					}
				}
			}.start();

		}
	}

}
