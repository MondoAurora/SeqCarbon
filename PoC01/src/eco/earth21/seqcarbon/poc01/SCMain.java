package eco.earth21.seqcarbon.poc01;

import java.io.IOException;

import javax.servlet.ServletException;
import javax.servlet.http.HttpServlet;
import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpServletResponse;

import org.eclipse.jetty.server.Server;
import org.eclipse.jetty.servlet.ServletHandler;

public class SCMain {
	
	static Server server;

	public static class ExampleServlet extends HttpServlet {

		private static final long serialVersionUID = 1L;

		@Override
		protected void doGet(HttpServletRequest request, HttpServletResponse response) throws ServletException, IOException {
			
			String str;
			str = request.getRequestURI();
			
//			if ( str.endsWith("/stop")) {
//				try {
//					server.stop();
//				} catch (Exception e) {
//					e.printStackTrace();
//				}
//			}
			str = request.getRequestURL().toString();
			
		response.setContentType("text/html");
		response.getWriter().println("<html> <body>\n"
				+ "<head><title>SeqCarbon PoC 01</title></head>"
				+ "SeqCarbon PoC - Hello, world! " + str + "\n"
				+ "</body></html>");
		response.setStatus(HttpServletResponse.SC_OK);
//		response.setContentType("application/json");
//		response.getWriter().println("{ \"status\": \"ok\"}");
//		response.setStatus(HttpServletResponse.SC_OK);
		}

	}

	public static void main(String[] args) throws Exception {
		// Create a server that listens on port 8080.
		 server = new Server(8080);
		ServletHandler handler = new ServletHandler();
		server.setHandler(handler);

		handler.addServletWithMapping(ExampleServlet.class, "/*");
		server.start();
		System.out.println("Server started!");

		// Keep the main thread alive while the server is running.
		server.join();
		
		System.out.println("Server stopped.");

	}

}
