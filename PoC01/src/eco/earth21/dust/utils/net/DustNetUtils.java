package eco.earth21.dust.utils.net;

import java.io.BufferedInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.security.cert.CertificateException;
import java.security.cert.X509Certificate;
import java.util.Collections;
import java.util.Map;
import java.util.Map.Entry;
import java.util.Set;
import java.util.TreeMap;

import javax.net.ssl.HostnameVerifier;
import javax.net.ssl.HttpsURLConnection;
import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;
import javax.servlet.http.HttpSession;

import org.xml.sax.InputSource;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustException;
import eco.earth21.dust.utils.DustUtils;
import eco.earth21.dust.utils.DustUtilsFile;

public class DustNetUtils implements DustNetConsts {

	public static int statusToRespCode(MindStatus s) {
		switch (s) {
		case Read:
			return HttpServletResponse.SC_CONTINUE;
		case ReadAccept:
			return HttpServletResponse.SC_OK;
		case Accept:
			return HttpServletResponse.SC_OK;
		case Pass:
			return HttpServletResponse.SC_OK;
		case Reject:
			return HttpServletResponse.SC_FORBIDDEN;
		case Error:
			return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;
		case Processing:
			return HttpServletResponse.SC_OK;
		case Waiting:
			return HttpServletResponse.SC_OK;
		}

		return HttpServletResponse.SC_INTERNAL_SERVER_ERROR;

	}

	public static String getContentType(File f) {
		String ct = null;

		String ext = DustUtils.getPostfix(f.getName(), ".").toLowerCase();

		switch (ext) {
		case "csv":
			ct = MEDIATYPE_UTF8_CSV;
			break;
		case "json":
			ct = MEDIATYPE_JSON;
			break;
		case "xml":
			ct = MEDIATYPE_UTF8_XML;
			break;
		case "html":
		case "xhtml":
			ct = MEDIATYPE_UTF8_HTML;
			break;

		case "jpg":
			ct = "image/jpeg";
			break;
		case "ico":
			ct = "image/x-icon";
			break;

		case "png":
		case "jpeg":
		case "gif":
		case "bmp":
			ct = "image/" + ext;
			break;
		}

		return ct;
	}

	private static long lastRequest;
	private static long waitMsec = 500;

	private static Object LOCK = new Object();

	private static File CACHE_ROOT;
	private static ThreadLocal<Map<String, File>> URL_REWRITES = new ThreadLocal<Map<String, File>>() {
		@Override
		protected Map<String, File> initialValue() {
			return new TreeMap<String, File>(Collections.reverseOrder());
		}
	};

	public static void setCacheRoot(String root) {
		CACHE_ROOT = new File(root);
	}

	public static File getCacheRoot() {
		return CACHE_ROOT;
	}

	public static HttpURLConnection connect(String url, String... headers) throws Exception {
		long now = System.currentTimeMillis();

		long diff = lastRequest - now + waitMsec;
		if (0 < diff) {
			synchronized (LOCK) {
				try {
					LOCK.wait(diff);
				} catch (Throwable t) {
					DustException.swallow(t);
				}
			}
		}

		lastRequest = System.currentTimeMillis();

//		url = URLEncoder.encode(url, XDC_CHARSET_UTF8).replace("+", "%20");
		HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();

		for (String h : headers) {
			int s = h.indexOf(":");
			String key = h.substring(0, s).trim();
			String val = h.substring(s + 1).trim();
			conn.setRequestProperty(key, val);
		}

		return conn;
	}

	public static void setRewrite(File root, Map<String, String> prefixes) throws Exception {
		Map<String, File> ur = URL_REWRITES.get();

		ur.clear();

		for (Map.Entry<String, String> ep : prefixes.entrySet()) {
			ur.put(ep.getKey(), new File(root, ep.getValue()).getCanonicalFile());
		}
	}

	public static InputSource resolveEntity(String url) throws IOException {
		return new InputSource(resolveEntityStream(url));
	}

	public static InputStream resolveEntityStream(String url) throws IOException {
		String path = DustUtils.getPostfix(url, "://");
		File fCache = new File(CACHE_ROOT, path);

		Set<Entry<String, File>> rewriteEntries = URL_REWRITES.get().entrySet();

		for (Map.Entry<String, File> ep : rewriteEntries) {
			String p = ep.getKey();
			if (url.startsWith(p)) {
				fCache = new File(ep.getValue(), url.substring(p.length()));
				if (!fCache.isFile()) {
					DustException.wrap(null, "Missing resolved cache file", fCache.getAbsolutePath(), "for url", url);
				}
				break;
			}
		}

		if (!fCache.isFile()) {
			try {
				DustUtilsFile.ensureDir(fCache.getParentFile());
				download(url, fCache);
			} catch (Throwable e) {
				DustException.wrap(e, "Downloading", url);
			}
		}

		if (fCache.isFile()) {
			return new FileInputStream(fCache);
		}

		return null;
	}

	// https://betterstack.com/community/questions/resolving-java-ssl-handshake-exception/
	public static void disableCertificateValidation() {
		try {
			TrustManager[] trustAllCerts = new TrustManager[] { new X509TrustManager() {
				public X509Certificate[] getAcceptedIssuers() {
					return null;
				}

				@Override
				public void checkClientTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
					// TODO Auto-generated method stub

				}

				@Override
				public void checkServerTrusted(java.security.cert.X509Certificate[] chain, String authType) throws CertificateException {
					// TODO Auto-generated method stub

				}
			} };

			SSLContext sc = SSLContext.getInstance("SSL");
			sc.init(null, trustAllCerts, new java.security.SecureRandom());
			HttpsURLConnection.setDefaultSSLSocketFactory(sc.getSocketFactory());
			HttpsURLConnection.setDefaultHostnameVerifier(new HostnameVerifier() {
				public boolean verify(String hostname, SSLSession session) {
					return true;
				}
			});
		} catch (Exception e) {
			e.printStackTrace();
		}
	}

	public static void download(String url, File file, String... headers) throws Exception {
		Dust.log(EventLevel.Info, "Downloading url", url, "to file", file.getCanonicalPath());

		HttpURLConnection conn = connect(url, headers);

		conn.setConnectTimeout(5000);
		conn.setReadTimeout(10000);

		String redirect = conn.getHeaderField("Location");
		if (redirect != null) {
			conn = connect(redirect, headers);
		}

		InputStream is = conn.getInputStream();

		if ("gzip".equals(conn.getContentEncoding())) {
			DustException.wrap(null, "Add Apache commons compress lib to the classpath");
//			try (GZIPInputStream i = new GZIPInputStream(is)) {
//				OutputStream o = Files.newOutputStream(file.toPath());
//				IOUtils.copy(i, o);
//			}
		} else {
			try (BufferedInputStream in = new BufferedInputStream(is); FileOutputStream fileOutputStream = new FileOutputStream(file)) {
				byte dataBuffer[] = new byte[1024];
				int bytesRead;
				while ((bytesRead = in.read(dataBuffer, 0, 1024)) != -1) {
					fileOutputStream.write(dataBuffer, 0, bytesRead);
				}
			}
		}
	}

	public static OutputStream getOutStream(Map<String, Object> params, String streamKey, String contentType) {
		HttpServletResponse resp = (HttpServletResponse) Dust.access(MindAccess.Peek, null, params, NET_ATT_SRVCALL_RESPONSE);
		if ( null == resp ) {
			return null;
		}
		resp.setContentType(contentType);
		OutputStream os = Dust.access(MindAccess.Peek, null, params, streamKey);
		return os;
	}

	public static String getUrl(Map<String, Object> params, boolean withQuery) {
		HttpServletRequest request = (HttpServletRequest) params.get(NET_ATT_SRVCALL_REQUEST);

		StringBuilder url = new StringBuilder();
		String scheme = request.getScheme();
		String serverName = request.getServerName();
		int serverPort = request.getServerPort();
		String requestURI = request.getRequestURI();
		String queryString = request.getQueryString(); // might be null

		url.append(scheme).append("://").append(serverName);

		if (serverPort != 80 && serverPort != 443) {
			url.append(":").append(serverPort);
		}

		url.append(requestURI);

		if (withQuery && (queryString != null)) {
			url.append('?').append(queryString);
		}

		return url.toString();
	}

	public static void setHeader(Map<String, Object> params, String name, String value) {
		HttpServletResponse resp = (HttpServletResponse) params.get(NET_ATT_SRVCALL_RESPONSE);
		resp.setHeader(name, value);
	}

	public static void dropSession(Map<String, Object> params) {
		HttpServletRequest request = (HttpServletRequest) params.get(NET_ATT_SRVCALL_REQUEST);
		HttpSession session = request.getSession(false);
		if (null != session) {
			session.invalidate();
		}
	}

	@SuppressWarnings("unchecked")
	public static <RetType> RetType getSessionData(Map<String, Object> params) {
		HttpServletRequest request = (HttpServletRequest) params.get(NET_ATT_SRVCALL_REQUEST);
		HttpSession session = request.getSession();
		Object sd = session.getAttribute(NET_ATT_sessionData);
		
		if ( null == sd ) {
			sd = new TreeMap<String, Object>();
			session.setAttribute(NET_ATT_sessionData, sd);
		}
		
		return (RetType) sd;
	}

	public static void redirect(Map<String, Object> params, String redirect) throws IOException {
		if (!DustUtils.isEmpty(redirect)) {
			HttpServletResponse response = Dust.access(MindAccess.Set, null, params, NET_ATT_SRVCALL_RESPONSE);
			response.sendRedirect(redirect);
		}
	}

}
