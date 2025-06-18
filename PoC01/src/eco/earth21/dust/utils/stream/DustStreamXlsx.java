package eco.earth21.dust.utils.stream;

import java.io.File;
import java.io.FileInputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.TreeMap;

import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import eco.earth21.dust.utils.DustUtils;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class DustStreamXlsx implements DustStreamConsts {

	public static void parseWorkbook(File from, GenAgent reader, String cmdWB, String cmdSheet, String cmdRow) throws Exception {

		Map<String, Object> data = new TreeMap<>();
		ArrayList<String> atts = new ArrayList<>();
		Map<String, Object> rowData = new TreeMap();

		try (FileInputStream file = new FileInputStream(from); Workbook wb = new XSSFWorkbook(file)) {
			int sc = wb.getNumberOfSheets();

			String wbPath = from.getParentFile().getAbsolutePath();
			data.put(XDC_path, wbPath);
			data.put(XDC_name, from.getName());
			data.put(XDC_size, sc);
			data.put(XDC_command, cmdWB);
			reader.agentBegin(data);

			for (int si = 0; si < sc; ++si) {
				Sheet sheet = wb.getSheetAt(si);

				atts.clear();
				int rc = sheet.getPhysicalNumberOfRows();

				int ri = 0;

				Row row = sheet.getRow(ri++);
				
				for (Cell cell : row) {
					int ci = cell.getColumnIndex();
					String s = cell.getStringCellValue();
					if ( !DustUtils.isEmpty(s) ) {
						DustUtils.safeArrPut(atts, ci, s, true);
					}
				}

				String sn = sheet.getSheetName();
				data.put(XDC_name, sn);
				data.put(XDC_members, atts);
				data.put(XDC_size, rc - 1);
				data.put(XDC_command, cmdSheet);
				data.remove(XDC_path);

				reader.agentBegin(data);

				Map<CellRangeAddress, Object> mrv = new HashMap<CellRangeAddress, Object>();
				for (CellRangeAddress cra : sheet.getMergedRegions()) {
					mrv.put(cra, null);
				}

				data.put(XDC_payload, rowData);
				data.remove(XDC_size);
				data.remove(XDC_members);
				
				for ( ; ri < rc; ++ri) {
					row = sheet.getRow(ri);
					rowData.clear();
					
					for (Cell cell : row) {
						int ci = cell.getColumnIndex();
						String colName = (atts.size() > ci) ? atts.get(ci) : "?";
						
//						if ( "date".equals(colName)) {
//							Dust.log(EventLevel.Trace, "hopp");
//						}
						int cellType = cell.getCellType();

						Object v = null;
						switch (cellType) {
						case Cell.CELL_TYPE_STRING:
							v = cell.getStringCellValue();
							break;
						case Cell.CELL_TYPE_NUMERIC:
							v = cell.getNumericCellValue();
//							Dust.log(EventLevel.Trace, "Numeric", sn, ri, colName, v);
							break;
						case Cell.CELL_TYPE_BOOLEAN:
							v = cell.getBooleanCellValue();
							break;
						case Cell.CELL_TYPE_FORMULA:
							v = cell.getNumericCellValue();
//							v = cell.getCellFormula();
							break;
						default:
							break;
						}

						if (null == v) {
							for (CellRangeAddress cra : mrv.keySet()) {
								if (cra.isInRange(ri, ci)) {
									v = mrv.get(cra);
									if (null != v) {
										rowData.put(colName, v);
									}
									break;
								}
							}
						} else {
							rowData.put(colName, v);

							for (CellRangeAddress cra : mrv.keySet()) {
								if (cra.isInRange(ri, ci)) {
									mrv.put(cra, v);
								}
							}
						}
					}

					if (!rowData.isEmpty()) {
						data.put(XDC_index, ri);
						data.put(XDC_command, cmdRow);
						reader.agentProcess(data);
					}
				}
				
				data.put(XDC_command, cmdSheet);
				data.put(XDC_name, sn);
				data.remove(XDC_payload);
				data.remove(XDC_index);
				data.remove(XDC_size);
				reader.agentEnd(data);
			}
			
			data.put(XDC_command, cmdWB);
			data.put(XDC_name, from.getName());
			data.put(XDC_path, wbPath);
			reader.agentEnd(data);
		}
	}
}
