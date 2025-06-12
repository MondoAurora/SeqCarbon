package eco.earth21.seqcarbon.poc01;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import eco.earth21.dust.Dust;
import eco.earth21.dust.utils.DustUtils;

@SuppressWarnings({ "unchecked", "rawtypes" })
public class SeqCarbonFootprintCalculator implements SeqCarbonConsts {

	SeqCarbonAgent seqCarbon;
	Object protocol;
	Map<String, Map<String, Object>> infoTable;

	String entity;

	Map<Object, Map<String, Object>> items = new TreeMap<>();
	Map<Object, ArrayList<Map<String, Object>>> itemJobs = new TreeMap<>();
	Set<Object> calculated = new TreeSet<>();

	public SeqCarbonFootprintCalculator(SeqCarbonAgent seqCarbon) {
		this.seqCarbon = seqCarbon;
	}

	public synchronized void recalc(String entity) {
		this.entity = entity;
		this.protocol = seqCarbon.mainProtocol;
		infoTable = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, seqCarbon.mainProtocol, SQC_infoTables);

		items.clear();
		itemJobs.clear();
		calculated.clear();

		ArrayList<Map<String, Object>> jobs = new ArrayList<>();

		for (Map<String, Object> i : seqCarbon.entityItems.get(entity)) {
			String type = SeqCarbonUtils.getType(i);
			Object target = i.get(XDC_target);

			switch (type) {
			case SQC_Job:
				jobs.add(i);
				Collection<String> out = SeqCarbonUtils.getValue(i, XDC_to);
				if (null == out) {
					DustUtils.safeGet(itemJobs, target, ARRAY_CREATOR).add(i);
				} else {
					String jt = Dust.access(MindAccess.Peek, null, i, "jobType");
					boolean update = Dust.access(MindAccess.Check, XDC_update, seqCarbon.mainProtocol, "types", jt, XDC_flags);

					if (update) {
						DustUtils.safeGet(itemJobs, target, ARRAY_CREATOR).add(i);
					} else {
						for (String t : out) {
							DustUtils.safeGet(itemJobs, t, ARRAY_CREATOR).add(i);
						}
					}
				}
				break;
			case SQC_Product:
				items.put(i.get(XDC_id), i);
				break;
			}
		}

		Comparator<Map> cmp = new DustUtils.MapComparator(XDC_date);
		for (ArrayList<Map<String, Object>> jobList : itemJobs.values()) {
			jobList.sort(cmp);
		}

		for (Map<String, Object> i : jobs) {
//			if (DustUtils.isEqual("LabMerchant:Job:19", i.get(XDC_id))) 
			{
				calcJobFootprint(i);
			}
		}

		for (Map<String, Object> i : items.values()) {
//			if (DustUtils.isEqual("LabMerchant:Product:8", i.get(XDC_id))) 
			{
				calcItemFootprint(i);
			}
		}

	}

	Map<String, Object> calcItemFootprint(Map<String, Object> item) {
		Object itemId = item.get(XDC_id);
		Map<String, Object> fp = seqCarbon.getFootprint(entity, itemId);

		if (calculated.add(itemId)) {
			ArrayList<Map<String, Object>> jobList = itemJobs.get(itemId);

			for (Map<String, Object> job : jobList) {
				updateFootprint(job, item, fp);
				Dust.log(EventLevel.Trace, "Item footprint update", itemId, job.get(XDC_id), fp);
			}
		}

		return fp;
	}

	void mergeIndicators(Map<String, Map> target, Map<String, Map> from) {
		if (null != from) {
			for (Map.Entry<String, Map> fe : from.entrySet()) {
				Map m = fe.getValue();
				String key = fe.getKey();
				mergeIndicator(target, key, m.get(XDC_unit), (double) m.get(XDC_value));
			}
		}
	}

	public void mergeIndicator(Map<String, Map> target, String k, Object u, double v) {
		Map tm = target.get(k);
		if (null == tm) {
			tm = new TreeMap();
			tm.put(XDC_unit, u);
			tm.put(XDC_value, v);
			target.put(k, tm);
		} else {
			Object tu = tm.get(XDC_unit);
			double tv = (double) tm.get(XDC_value);

			if (!DustUtils.isEqual(tu, u)) {
				Dust.log(EventLevel.Warning, "Should convert unit from", u, "to", tm);
			}

			tm.put(XDC_value, tv + v);
		}
	}

	void updateFootprint(Map<String, Object> job, Map<String, Object> item, Map<String, Object> fp) {
		Object jobId = job.get(XDC_id);
		Map aggr = new TreeMap((Map) seqCarbon.getFootprint(entity, jobId).getOrDefault(SQC_indicators, Collections.EMPTY_MAP));
		Map ind;
		Collection list;

		list = SeqCarbonUtils.getValue(job, XDC_from);

		if (null == list) {
			Object t = job.get(XDC_target);
			Map<String, Object> src = items.get(t);
			if ((null != src) && (item != src)) {
				ind = (Map) calcItemFootprint(src).get(SQC_indicators);
				mergeIndicators(aggr, ind);
			}
		} else {
			for (Object from : list) {
				Map<String, Object> src = items.get(from);
				if (null != src) {
					ind = (Map) calcItemFootprint(src).get(SQC_indicators);
					mergeIndicators(aggr, ind);
				}
			}
		}

		list = SeqCarbonUtils.getValue(job, XDC_to);

		if (null != list) {
			String jt = Dust.access(MindAccess.Peek, null, job, "jobType");
			boolean update = Dust.access(MindAccess.Check, XDC_update, seqCarbon.mainProtocol, "types", jt, XDC_flags);

			if (!update) {

				double amount = Dust.access(MindAccess.Peek, 0.0, item, SQC_amount, XDC_value);
				double sum = 0.0;

				for (Object to : list) {
					double a = Dust.access(MindAccess.Peek, 0.0, items.get(to), SQC_amount, XDC_value);
					sum += a;
				}

				double ratio = amount / sum;

				for (Object i : aggr.values()) {
					Map im = (Map) i;
					double iv = (double) im.get(XDC_value);
					im.put(XDC_value, iv * ratio);
				}
			}
		}

		Map targetIndicators = DustUtils.safeGet(fp, SQC_indicators, MAP_CREATOR);
		if (jobId.equals(item.get(SQC_startJob))) {
			targetIndicators.clear();
		}

		mergeIndicators(targetIndicators, aggr);
	}

	public void calcJobFootprint(Map<String, Object> job) {
		Object itemId = job.get(XDC_id);
		Map<String, Object> fp = seqCarbon.getFootprint(entity, itemId);
		Map<String, Map> indicators = DustUtils.safeGet(fp, SQC_indicators, MAP_CREATOR);

		indicators.clear();

		for (String infoField : infoTable.keySet()) {
			Map<String, Map<String, Object>> iv = SeqCarbonUtils.getValue(job, infoField, Collections.EMPTY_MAP);

			for (Map.Entry<String, Map<String, Object>> ive : iv.entrySet()) {
				Map<String, Object> ivv = ive.getValue();
				Map<String, Map<String, Map<String, Object>>> tv = Dust.access(MindAccess.Peek, Collections.EMPTY_MAP, infoTable, infoField, ive.getKey());

				double amount = (double) ivv.getOrDefault(XDC_value, 0.0);

				for (Map.Entry<String, Map<String, Map<String, Object>>> tve : tv.entrySet()) {
					String eType = tve.getKey();
					Map<String, Object> eFactor = Dust.access(MindAccess.Peek, 1.0, tve.getValue(), ivv.get(XDC_unit));

					double multiplier = (double) eFactor.getOrDefault(XDC_value, 1.0);
					double eVal = amount * multiplier;

					mergeIndicator(indicators, eType, eFactor.get(XDC_unit), eVal);
				}
			}
		}

		Map<String, Map> iLocal = SeqCarbonUtils.getValue(job, SQC_indicators);
		if (null != iLocal) {
			mergeIndicators(indicators, iLocal);
		}

		Dust.log(EventLevel.Trace, "Job footprint", itemId, fp);
	}
}
