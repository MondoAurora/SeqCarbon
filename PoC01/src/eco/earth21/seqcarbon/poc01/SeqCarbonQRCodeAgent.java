package eco.earth21.seqcarbon.poc01;

import java.awt.image.BufferedImage;
import java.io.OutputStream;
import java.util.Map;
import java.util.Objects;

import javax.imageio.ImageIO;

import eco.earth21.dust.Dust;
import eco.earth21.dust.DustConsts.GenAgent;
import eco.earth21.dust.utils.net.DustNetConsts;
import eco.earth21.dust.utils.net.DustNetUtils;
import io.nayuki.fastqrcodegen.QrCode;

public class SeqCarbonQRCodeAgent extends GenAgent implements SeqCarbonConsts, DustNetConsts {
	SeqCarbonAgent seqCarbon;

	@Override
	protected MindStatus agentInit(Map<String, Object> params) throws Exception {

		String str;

		str = Dust.access(MindAccess.Peek, ".", params, SQC_seqCarbon);

		seqCarbon = Dust.getAgent(str);

		return MindStatus.Accept;
	}

	@Override
	public MindStatus agentProcess(Map<String, Object> params) throws Exception {
		MindStatus ret = MindStatus.Accept;

		String c = Dust.access(MindAccess.Peek, "", params, XDC_command);
		int cmdSplit = c.indexOf("/");
		String cmd = c.substring(0, cmdSplit);
		String eid = c.substring(cmdSplit + 1).replace('/', ':');
		Map<String, Object> target = seqCarbon.getItem(eid);

		if (null == target) {
			return MindStatus.Reject;
		}

		switch (cmd) {
		case XDC_CMD_GEN_get:
			String str = DustNetUtils.getUrl(params, false);
			
			str = str.replace("/qrcode/", "/data/");
			str = str.replace("localhost:8080", "seqcarbon.earth21.eco");

			QrCode qr = QrCode.encodeText(str, QrCode.Ecc.HIGH);
			BufferedImage img = toImage(qr, 6, 2, 0xFFFFFF, 0x000000);

			OutputStream os = DustNetUtils.getOutStream(params, XDC_targetStream, "image/png");

			ImageIO.write(img, "png", os);
			break;
		}

		return ret;
	}

	private static BufferedImage toImage(QrCode qr, int scale, int border, int lightColor, int darkColor) {
		Objects.requireNonNull(qr);
		if (scale <= 0 || border < 0)
			throw new IllegalArgumentException("Value out of range");
		if (border > Integer.MAX_VALUE / 2 || qr.size + border * 2L > Integer.MAX_VALUE / scale)
			throw new IllegalArgumentException("Scale or border too large");

		BufferedImage result = new BufferedImage((qr.size + border * 2) * scale, (qr.size + border * 2) * scale, BufferedImage.TYPE_INT_RGB);
		for (int y = 0; y < result.getHeight(); y++) {
			for (int x = 0; x < result.getWidth(); x++) {
				boolean color = qr.getModule(x / scale - border, y / scale - border);
				result.setRGB(x, y, color ? darkColor : lightColor);
			}
		}
		return result;
	}

}
