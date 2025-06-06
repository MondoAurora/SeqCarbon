package eco.earth21.dust.utils;

import java.io.File;
import java.io.FileFilter;
import java.io.IOException;

public class DustUtilsFile extends DustUtils implements DustUtilsConsts {

	public static void ensureDir(File f) throws Exception {
		if ( !f.isDirectory() && !f.mkdirs() ) {
			throw new IOException("failed to create directory " + f);
		}
	}

	public static String addHash2(String str) {
		return addHash2(str, ".");
	}

	public static String addHash2(String str, String sep) {
		return new StringBuilder(getHash2(str, sep)).append(File.separator).append(str).toString();
	}

	public static String getHash2(String str) {
		return getHash2(str, ".");
	}

	public static String getHash2(String str, String sep) {
		return DustUtils.getHash2(cutPostfix(str, sep), File.separator);
	}

	public static boolean exists(Object... pathSegments) {
		String path = DustUtils.sbAppend(null, File.separator, false, pathSegments).toString();
		
		return new File(path).exists();
	}
	
	public static final FileFilter FF_DIR = new FileFilter() {
		@Override
		public boolean accept(File f) {
			return f.isDirectory();
		}
	};
	
	public static class ExtFilter implements FileFilter {
		String ext;
		
		public ExtFilter(String ext) {
			this.ext = ext.toLowerCase();
		}


		@Override
		public boolean accept(File f) {
			return f.getName().toLowerCase().endsWith(ext);
		}
	}

	
	public static enum FileProcessMode {
		files(true, false), directories(false, true), all(true, true);
		
		public final boolean f;
		public final boolean d;
		
		FileProcessMode(boolean f, boolean d) {
			this.f = f;
			this.d = d;
		}
	}

	public static abstract class FileProcessor {
		public final FileProcessMode mode;
		
		public FileProcessor(FileProcessMode mode) {
			this.mode = mode;
		}
		public FileProcessor() {
			this(FileProcessMode.files);
		}
		
		public abstract boolean processFile(File f);
	}
	
	// returns count of processed files on success, negative if proc terminated the visit
	public static int procRecursive(File f, FileProcessor proc, FileFilter ff) {
		int count = 0;

		if ( null != f ) {
			if ( f.isFile()) {
				if ( ((null == ff) || ff.accept(f) ) && proc.mode.f ) {
					++count;
					if ( !proc.processFile(f) ) {
						return -count;
					}
				}
			} else {
				for (File fl : f.listFiles()) {
					int c = procRecursive(fl, proc, ff);
					if ( c < 0 ) {
						return (-count) + c;
					} else {
						count += c;
					}
				}
			}
		}

		return count;
	}

}
