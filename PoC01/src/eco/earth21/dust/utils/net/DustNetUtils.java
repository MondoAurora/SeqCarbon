package eco.earth21.dust.utils.net;

import java.io.File;

import javax.servlet.http.HttpServletResponse;

import eco.earth21.dust.utils.DustUtils;

public class DustNetUtils implements DustNetConsts {
	
	public static int statusToRespCode(MindStatus s) {
		switch ( s ) {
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

		switch ( ext ) {
		case "csv":
			ct = MEDIATYPE_UTF8_CSV;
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
}
