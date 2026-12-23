package com.sciclife.wrongbook.export;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.List;
import org.apache.poi.xwpf.usermodel.BreakType;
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
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.BaseFont;
import com.lowagie.text.pdf.ColumnText;
import com.lowagie.text.pdf.PdfPageEventHelper;
import com.lowagie.text.pdf.PdfWriter;
import com.sciclife.common.exception.ServiceException;
import com.sciclife.common.utils.StringUtils;
import com.sciclife.wrongbook.domain.WbPaper;
import com.sciclife.wrongbook.domain.WbPaperQuestion;
import com.sciclife.wrongbook.domain.WbQuestion;

/**
 * 试卷文档导出：PDF（OpenPDF）与Word（POI XWPF）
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

    /** 题干开头的题号，导出时去掉避免与试卷题号重复 */
    private static final java.util.regex.Pattern QUESTION_NUMBER_PREFIX = java.util.regex.Pattern
            .compile("^\\s*[(（]?\\s*\\d{1,3}\\s*[.．、)）](?!\\d)\\s*");

    @Autowired
    private WbPdfFontProvider pdfFontProvider;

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

            Font bodyFont = new Font(baseFont, 12, Font.NORMAL);
            Font numberFont = new Font(baseFont, 12, Font.BOLD);
            Font scoreFont = new Font(baseFont, 10.5f, Font.NORMAL, java.awt.Color.DARK_GRAY);
            for (int i = 0; i < items.size(); i++)
            {
                WbPaperQuestion item = items.get(i);
                String content = item.getQuestion() == null ? "" : StringUtils.defaultString(item.getQuestion().getContent());
                addPdfBody(document, numberFont, scoreFont, bodyFont, i + 1, item.getScore(),
                        stripQuestionNumber(content));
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
                    WbPaperQuestion item = items.get(i);
                    WbQuestion question = item.getQuestion();
                    String answer = question == null ? "" : StringUtils.defaultString(question.getAnswer(), "略");
                    addPdfAnswer(document, answerLabelFont, answerFont, i + 1, "答案：", answer);
                    if (question != null && StringUtils.isNotEmpty(question.getAnalysis()))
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

            for (int i = 0; i < items.size(); i++)
            {
                WbPaperQuestion item = items.get(i);
                String content = item.getQuestion() == null ? "" : StringUtils.defaultString(item.getQuestion().getContent());
                XWPFParagraph paragraph = document.createParagraph();
                paragraph.setSpacingAfter(160);
                paragraph.setSpacingBetween(1.35);

                XWPFRun numberRun = paragraph.createRun();
                applyFont(numberRun, 12, true, null);
                numberRun.setText((i + 1) + "．");

                XWPFRun scoreRun = paragraph.createRun();
                applyFont(scoreRun, 10, false, "666666");
                scoreRun.setText("（" + formatScore(item.getScore()) + "分）");

                XWPFRun contentRun = paragraph.createRun();
                applyFont(contentRun, 12, false, null);
                addMultilineText(contentRun, stripQuestionNumber(content));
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
                    WbPaperQuestion item = items.get(i);
                    WbQuestion question = item.getQuestion();
                    String answer = question == null ? "" : StringUtils.defaultString(question.getAnswer(), "略");

                    XWPFParagraph answerParagraph = document.createParagraph();
                    answerParagraph.setSpacingAfter(80);
                    answerParagraph.setSpacingBetween(1.3);
                    XWPFRun answerLabelRun = answerParagraph.createRun();
                    applyFont(answerLabelRun, 12, true, null);
                    answerLabelRun.setText((i + 1) + "．答案：");
                    XWPFRun answerRun = answerParagraph.createRun();
                    applyFont(answerRun, 12, false, null);
                    addMultilineText(answerRun, answer);

                    if (question != null && StringUtils.isNotEmpty(question.getAnalysis()))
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

    private void addPdfBody(Document document, Font numberFont, Font scoreFont, Font bodyFont, int index,
            BigDecimal score, String content) throws Exception
    {
        String[] lines = StringUtils.defaultString(content).split("\r?\n", -1);
        Paragraph first = new Paragraph();
        first.add(new Chunk(index + "．", numberFont));
        first.add(new Chunk("（" + formatScore(score) + "分）", scoreFont));
        first.add(new Chunk(lines.length > 0 ? lines[0] : "", bodyFont));
        first.setLeading(22f);
        first.setSpacingAfter(lines.length > 1 ? 0f : 14f);
        document.add(first);
        for (int i = 1; i < lines.length; i++)
        {
            Paragraph paragraph = new Paragraph(lines[i], bodyFont);
            paragraph.setLeading(22f);
            paragraph.setSpacingAfter(i == lines.length - 1 ? 14f : 0f);
            document.add(paragraph);
        }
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

    /**
     * 去掉题干开头自带的题号
     *
     * @param content 题干
     * @return 题干
     */
    private String stripQuestionNumber(String content)
    {
        if (StringUtils.isEmpty(content))
        {
            return StringUtils.defaultString(content);
        }
        return QUESTION_NUMBER_PREFIX.matcher(content).replaceFirst("");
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
