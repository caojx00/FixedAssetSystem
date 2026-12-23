package com.sciclife.wrongbook.export;

import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import javax.imageio.ImageIO;
import org.apache.poi.xwpf.usermodel.BreakType;
import org.apache.poi.xwpf.usermodel.LineSpacingRule;
import org.apache.poi.xwpf.usermodel.ParagraphAlignment;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFRun;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTBody;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageMar;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTPageSz;
import org.openxmlformats.schemas.wordprocessingml.x2006.main.CTSectPr;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import com.lowagie.text.Chunk;
import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.Image;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.Rectangle;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.wrongbook.constant.WbConstants;
import com.sciclife.wrongbook.domain.WbPaper;
import com.sciclife.wrongbook.domain.WbPaperQuestion;
import com.sciclife.wrongbook.domain.WbQuestion;
import com.sciclife.wrongbook.util.WbFileStorage;

/**
 * 试卷文档导出：PDF（OpenPDF）与Word（POI XWPF），题目按图片排版
 *
 * @author ruoyi
 */
@Component
public class WbPaperDocumentExporter
{
    private static final Logger log = LoggerFactory.getLogger(WbPaperDocumentExporter.class);

    /** Word正文字体 */
    private static final String WORD_EAST_ASIA_FONT = "宋体";

    /** Word西文字体 */
    private static final String WORD_ASCII_FONT = "Times New Roman";

    /** A4纸张宽度（twips） */
    private static final int PAGE_WIDTH = 11906;

    /** A4纸张高度（twips） */
    private static final int PAGE_HEIGHT = 16838;

    /** Word版心宽度（EMU） */
    private static final long WORD_CONTENT_WIDTH_EMU = (PAGE_WIDTH - 1247L * 2) * 635L;

    /** Word版心高度（EMU） */
    private static final long WORD_CONTENT_HEIGHT_EMU = (PAGE_HEIGHT - 1440L * 2) * 635L;

    /** 毫米转磅 */
    private static final float MM_TO_POINTS = 72f / 25.4f;

    @Autowired
    private WbPdfFontProvider pdfFontProvider;

    @Autowired
    private WbFileStorage wbFileStorage;

    /**
     * 生成PDF试卷
     *
     * @param paper 试卷
     * @param items 试卷题目
     * @return PDF字节
     */
    public byte[] buildPdf(WbPaper paper, List<WbPaperQuestion> items)
    {
        BaseFont baseFont = pdfFontProvider.getBaseFont();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 56f, 56f, 64f, 56f);
        try
        {
            PdfWriter writer = PdfWriter.getInstance(document, out);
            writer.setPageEvent(new PageNumberEvent(baseFont));
            document.addTitle(paper.getTitle());
            document.addCreator("FixedAssetSystem 错题本");
            document.open();

            Font titleFont = new Font(baseFont, 20, Font.BOLD);
            Paragraph title = new Paragraph(paper.getTitle(), titleFont);
            title.setAlignment(Element.ALIGN_CENTER);
            title.setSpacingAfter(8f);
            document.add(title);

            Font metaFont = new Font(baseFont, 10.5f, Font.NORMAL, java.awt.Color.DARK_GRAY);
            Paragraph meta = new Paragraph(metaText(paper), metaFont);
            meta.setAlignment(Element.ALIGN_CENTER);
            meta.setSpacingAfter(6f);
            document.add(meta);

            Font tipFont = new Font(baseFont, 10.5f, Font.NORMAL, java.awt.Color.DARK_GRAY);
            Paragraph tip = new Paragraph("姓名：____________    班级：____________    得分：____________", tipFont);
            tip.setAlignment(Element.ALIGN_CENTER);
            tip.setSpacingAfter(18f);
            document.add(tip);

            Font spacerFont = new Font(baseFont, 12, Font.NORMAL);
            for (WbPaperQuestion item : items)
            {
                byte[] imageBytes = loadImage(item.getQuestion());
                if (imageBytes == null)
                {
                    log.warn("试卷题目无可用图片，PDF中跳过，questionId={}", item.getQuestionId());
                    continue;
                }
                addPdfQuestionImage(document, imageBytes, effectiveGap(paper, item), spacerFont);
            }

            if (WbPaper.INCLUDE_ANSWER_YES.equals(paper.getIncludeAnswer()))
            {
                document.newPage();
                Font answerTitleFont = new Font(baseFont, 16, Font.BOLD);
                Paragraph answerTitle = new Paragraph("参考答案与解析", answerTitleFont);
                answerTitle.setAlignment(Element.ALIGN_CENTER);
                answerTitle.setSpacingAfter(16f);
                document.add(answerTitle);

                Font answerLabelFont = new Font(baseFont, 12, Font.BOLD);
                Font answerFont = new Font(baseFont, 12, Font.NORMAL);
                Font analysisFont = new Font(baseFont, 11, Font.NORMAL, java.awt.Color.DARK_GRAY);
                for (int i = 0; i < items.size(); i++)
                {
                    WbQuestion question = items.get(i).getQuestion();
                    if (question == null)
                    {
                        continue;
                    }
                    boolean hasAnswer = StringUtils.isNotEmpty(question.getAnswer());
                    boolean hasAnalysis = StringUtils.isNotEmpty(question.getAnalysis());
                    if (!hasAnswer && !hasAnalysis)
                    {
                        continue;
                    }
                    if (hasAnswer)
                    {
                        addPdfAnswer(document, answerLabelFont, answerFont, i + 1, "答案：", question.getAnswer());
                    }
                    if (hasAnalysis)
                    {
                        addPdfAnswer(document, new Font(baseFont, 11, Font.BOLD), analysisFont, i + 1, "解析：",
                                question.getAnalysis());
                    }
                }
            }
            document.close();
            return out.toByteArray();
        }
        catch (Exception e)
        {
            if (document.isOpen())
            {
                try
                {
                    document.close();
                }
                catch (Exception ignored)
                {
                }
            }
            log.error("生成PDF试卷失败, paperId={}", paper.getPaperId(), e);
            throw new ServiceException("生成PDF试卷失败：" + e.getMessage());
        }
    }

    /**
     * 生成Word试卷
     *
     * @param paper 试卷
     * @param items 试卷题目
     * @return docx字节
     */
    public byte[] buildWord(WbPaper paper, List<WbPaperQuestion> items)
    {
        try (XWPFDocument document = new XWPFDocument();
                ByteArrayOutputStream out = new ByteArrayOutputStream())
        {
            initPage(document);
            document.getProperties().getCoreProperties().setTitle(paper.getTitle());

            XWPFParagraph titleParagraph = document.createParagraph();
            titleParagraph.setAlignment(ParagraphAlignment.CENTER);
            titleParagraph.setSpacingAfter(160);
            XWPFRun titleRun = titleParagraph.createRun();
            applyFont(titleRun, 20, true, null);
            titleRun.setText(paper.getTitle());

            XWPFParagraph metaParagraph = document.createParagraph();
            metaParagraph.setAlignment(ParagraphAlignment.CENTER);
            metaParagraph.setSpacingAfter(120);
            XWPFRun metaRun = metaParagraph.createRun();
            applyFont(metaRun, 10, false, "666666");
            metaRun.setText(metaText(paper));

            XWPFParagraph tipParagraph = document.createParagraph();
            tipParagraph.setAlignment(ParagraphAlignment.CENTER);
            tipParagraph.setSpacingAfter(240);
            XWPFRun tipRun = tipParagraph.createRun();
            applyFont(tipRun, 10, false, "666666");
            tipRun.setText("姓名：____________    班级：____________    得分：____________");

            for (WbPaperQuestion item : items)
            {
                byte[] imageBytes = loadImage(item.getQuestion());
                if (imageBytes == null)
                {
                    log.warn("试卷题目无可用图片，Word中跳过，questionId={}", item.getQuestionId());
                    continue;
                }
                addWordQuestionImage(document, imageBytes, effectiveGap(paper, item));
            }

            if (WbPaper.INCLUDE_ANSWER_YES.equals(paper.getIncludeAnswer()))
            {
                XWPFParagraph pageBreakParagraph = document.createParagraph();
                pageBreakParagraph.createRun().addBreak(BreakType.PAGE);

                XWPFParagraph answerTitleParagraph = document.createParagraph();
                answerTitleParagraph.setAlignment(ParagraphAlignment.CENTER);
                answerTitleParagraph.setSpacingAfter(240);
                XWPFRun answerTitleRun = answerTitleParagraph.createRun();
                applyFont(answerTitleRun, 16, true, null);
                answerTitleRun.setText("参考答案与解析");

                for (int i = 0; i < items.size(); i++)
                {
                    WbQuestion question = items.get(i).getQuestion();
                    if (question == null)
                    {
                        continue;
                    }
                    boolean hasAnswer = StringUtils.isNotEmpty(question.getAnswer());
                    boolean hasAnalysis = StringUtils.isNotEmpty(question.getAnalysis());
                    if (!hasAnswer && !hasAnalysis)
                    {
                        continue;
                    }
                    if (hasAnswer)
                    {
                        XWPFParagraph answerParagraph = document.createParagraph();
                        answerParagraph.setSpacingAfter(80);
                        answerParagraph.setSpacingBetween(1.3);
                        XWPFRun answerLabelRun = answerParagraph.createRun();
                        applyFont(answerLabelRun, 12, true, null);
                        answerLabelRun.setText((i + 1) + "．答案：");
                        XWPFRun answerRun = answerParagraph.createRun();
                        applyFont(answerRun, 12, false, null);
                        addMultilineText(answerRun, question.getAnswer());
                    }
                    if (hasAnalysis)
                    {
                        XWPFParagraph analysisParagraph = document.createParagraph();
                        analysisParagraph.setSpacingAfter(120);
                        analysisParagraph.setSpacingBetween(1.3);
                        XWPFRun analysisLabelRun = analysisParagraph.createRun();
                        applyFont(analysisLabelRun, 11, true, null);
                        analysisLabelRun.setText((i + 1) + "．解析：");
                        XWPFRun analysisRun = analysisParagraph.createRun();
                        applyFont(analysisRun, 11, false, "666666");
                        addMultilineText(analysisRun, question.getAnalysis());
                    }
                }
            }
            document.write(out);
            return out.toByteArray();
        }
        catch (Exception e)
        {
            log.error("生成Word试卷失败, paperId={}", paper.getPaperId(), e);
            throw new ServiceException("生成Word试卷失败：" + e.getMessage());
        }
    }

    /**
     * 在PDF中按版心宽度放置题目图片，并在图片后留出作答空白
     *
     * @param document PDF文档
     * @param imageBytes 图片字节
     * @param gap 作答空白（毫米）
     * @param spacerFont 空白占位字体
     * @throws Exception 导出异常
     */
    private void addPdfQuestionImage(Document document, byte[] imageBytes, int gap, Font spacerFont) throws Exception
    {
        Image image = Image.getInstance(imageBytes);
        float contentWidth = document.right() - document.left();
        float contentHeight = document.top() - document.bottom();
        float width = contentWidth;
        float height = image.getHeight() * width / image.getWidth();
        if (height > contentHeight)
        {
            height = contentHeight;
            width = image.getWidth() * height / image.getHeight();
        }
        image.scaleAbsolute(width, height);
        image.setAlignment(Element.ALIGN_CENTER);
        document.add(image);

        if (gap > 0)
        {
            // 固定高度的无边框表格行占位，保证毫米数准确且页底空间不足时整体换页
            PdfPTable gapTable = new PdfPTable(1);
            gapTable.setWidthPercentage(100f);
            gapTable.setSplitLate(true);
            PdfPCell gapCell = new PdfPCell(new Phrase(" ", spacerFont));
            gapCell.setBorder(Rectangle.NO_BORDER);
            gapCell.setPadding(0f);
            gapCell.setFixedHeight(gap * MM_TO_POINTS);
            gapTable.addCell(gapCell);
            document.add(gapTable);
        }
    }

    /**
     * 在Word中按版心宽度放置题目图片，并在图片后留出作答空白
     *
     * @param document Word文档
     * @param imageBytes 图片字节
     * @param gap 作答空白（毫米）
     * @throws Exception 导出异常
     */
    private void addWordQuestionImage(XWPFDocument document, byte[] imageBytes, int gap) throws Exception
    {
        BufferedImage buffered = ImageIO.read(new ByteArrayInputStream(imageBytes));
        if (buffered == null || buffered.getWidth() <= 0 || buffered.getHeight() <= 0)
        {
            log.warn("试卷题目图片无法解析，Word中跳过");
            return;
        }
        long width = WORD_CONTENT_WIDTH_EMU;
        long height = Math.round(buffered.getHeight() * (double) width / buffered.getWidth());
        if (height > WORD_CONTENT_HEIGHT_EMU)
        {
            height = WORD_CONTENT_HEIGHT_EMU;
            width = Math.round(buffered.getWidth() * (double) height / buffered.getHeight());
        }

        XWPFParagraph paragraph = document.createParagraph();
        paragraph.setAlignment(ParagraphAlignment.CENTER);
        paragraph.setSpacingBefore(0);
        paragraph.setSpacingAfter(0);
        XWPFRun run = paragraph.createRun();
        run.addPicture(new ByteArrayInputStream(imageBytes), pictureType(imageBytes), "question",
                (int) width, (int) height);

        if (gap > 0)
        {
            // 固定行高的空段落，保证作答空白不被页底裁掉
            XWPFParagraph gapParagraph = document.createParagraph();
            gapParagraph.setSpacingBefore(0);
            gapParagraph.setSpacingAfter(0);
            gapParagraph.setSpacingBetween(gap * MM_TO_POINTS, LineSpacingRule.EXACT);
            gapParagraph.createRun().setText(" ");
        }
    }

    /**
     * 读取题目图片，优先去手写图，其次原图
     *
     * @param question 错题
     * @return 图片字节，不可用时返回null
     */
    private byte[] loadImage(WbQuestion question)
    {
        if (question == null)
        {
            return null;
        }
        byte[] bytes = readImage(question.getCleanImage());
        if (bytes == null)
        {
            bytes = readImage(question.getOriginalImage());
        }
        return bytes;
    }

    private byte[] readImage(String path)
    {
        if (StringUtils.isEmpty(path))
        {
            return null;
        }
        try
        {
            return wbFileStorage.read(path);
        }
        catch (RuntimeException e)
        {
            log.warn("试卷图片读取失败，已跳过：{}", path);
            return null;
        }
    }

    /**
     * 取本题实际作答空白：单题设置优先，否则用试卷全局值
     *
     * @param paper 试卷
     * @param item 题目关联
     * @return 毫米
     */
    private int effectiveGap(WbPaper paper, WbPaperQuestion item)
    {
        if (item.getGap() != null)
        {
            return item.getGap();
        }
        return paper.getQuestionGap() == null ? WbConstants.DEFAULT_QUESTION_GAP : paper.getQuestionGap();
    }

    /**
     * 试卷标题下的说明信息
     *
     * @param paper 试卷
     * @return 说明
     */
    private String metaText(WbPaper paper)
    {
        StringBuilder text = new StringBuilder();
        text.append("年级：").append(StringUtils.defaultString(paper.getGrade()))
                .append("    科目：").append(StringUtils.defaultString(paper.getSubject()))
                .append("    题量：").append(paper.getQuestionCount() == null ? 0 : paper.getQuestionCount()).append(" 题")
                .append("    满分：").append(formatScore(paper.getTotalScore())).append(" 分");
        if (StringUtils.isNotEmpty(paper.getRemark()))
        {
            text.append("    备注：").append(paper.getRemark());
        }
        return text.toString();
    }

    private void addPdfAnswer(Document document, Font labelFont, Font textFont, int index, String label, String text)
            throws Exception
    {
        String[] lines = StringUtils.defaultString(text).split("\r?\n", -1);
        Paragraph first = new Paragraph();
        first.add(new Chunk(index + "．" + label, labelFont));
        first.add(new Chunk(lines.length > 0 ? lines[0] : "", textFont));
        first.setLeading(21f);
        first.setSpacingAfter(lines.length > 1 ? 0f : 10f);
        document.add(first);
        for (int i = 1; i < lines.length; i++)
        {
            Paragraph paragraph = new Paragraph(lines[i], textFont);
            paragraph.setLeading(21f);
            paragraph.setSpacingAfter(i == lines.length - 1 ? 10f : 0f);
            document.add(paragraph);
        }
    }

    private void initPage(XWPFDocument document)
    {
        CTBody body = document.getDocument().getBody();
        CTSectPr sectPr = body.isSetSectPr() ? body.getSectPr() : body.addNewSectPr();
        CTPageSz pageSz = sectPr.isSetPgSz() ? sectPr.getPgSz() : sectPr.addNewPgSz();
        pageSz.setW(BigInteger.valueOf(PAGE_WIDTH));
        pageSz.setH(BigInteger.valueOf(PAGE_HEIGHT));
        CTPageMar pageMar = sectPr.isSetPgMar() ? sectPr.getPgMar() : sectPr.addNewPgMar();
        pageMar.setTop(BigInteger.valueOf(1440));
        pageMar.setBottom(BigInteger.valueOf(1440));
        pageMar.setLeft(BigInteger.valueOf(1247));
        pageMar.setRight(BigInteger.valueOf(1247));
        pageMar.setHeader(BigInteger.valueOf(851));
        pageMar.setFooter(BigInteger.valueOf(992));
        pageMar.setGutter(BigInteger.ZERO);
    }

    /**
     * 设置run的中英文字体、字号、颜色
     *
     * @param run 文本run
     * @param size 字号（磅）
     * @param bold 是否加粗
     * @param color 颜色，可为空
     */
    private void applyFont(XWPFRun run, int size, boolean bold, String color)
    {
        run.setFontSize(size);
        run.setBold(bold);
        run.setFontFamily(WORD_EAST_ASIA_FONT, XWPFRun.FontCharRange.eastAsia);
        run.setFontFamily(WORD_ASCII_FONT, XWPFRun.FontCharRange.ascii);
        run.setFontFamily(WORD_ASCII_FONT, XWPFRun.FontCharRange.hAnsi);
        if (StringUtils.isNotEmpty(color))
        {
            run.setColor(color);
        }
    }

    /**
     * 写入多行文本，换行转为Word换行符
     *
     * @param run 文本run
     * @param text 文本
     */
    private void addMultilineText(XWPFRun run, String text)
    {
        String[] lines = StringUtils.defaultString(text).split("\r?\n", -1);
        for (int i = 0; i < lines.length; i++)
        {
            if (i > 0)
            {
                run.addBreak();
            }
            run.setText(lines[i]);
        }
    }

    private int pictureType(byte[] imageBytes)
    {
        if (imageBytes.length > 1 && (imageBytes[0] & 0xFF) == 0xFF && (imageBytes[1] & 0xFF) == 0xD8)
        {
            return XWPFDocument.PICTURE_TYPE_JPEG;
        }
        return XWPFDocument.PICTURE_TYPE_PNG;
    }

    /**
     * 分值去掉多余的0
     *
     * @param score 分值
     * @return 文本
     */
    private String formatScore(BigDecimal score)
    {
        if (score == null)
        {
            return "0";
        }
        return score.stripTrailingZeros().toPlainString();
    }

    /**
     * PDF页脚页码
     */
    private static class PageNumberEvent extends PdfPageEventHelper
    {
        private final BaseFont baseFont;

        PageNumberEvent(BaseFont baseFont)
        {
            this.baseFont = baseFont;
        }

        @Override
        public void onEndPage(PdfWriter writer, Document document)
        {
            Font font = new Font(baseFont, 9, Font.NORMAL, java.awt.Color.GRAY);
            ColumnText.showTextAligned(writer.getDirectContent(), Element.ALIGN_CENTER,
                    new Phrase("第 " + writer.getPageNumber() + " 页", font),
                    (document.left() + document.right()) / 2, 32, 0);
        }
    }
}
