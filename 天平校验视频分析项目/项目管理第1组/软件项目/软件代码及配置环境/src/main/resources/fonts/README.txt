PDF 中文字体说明
=================

本项目已内置开源字体 NotoSansSC.ttf（SIL Open Font License），
application.yml 默认：

    app.pdf-font-path: /fonts/NotoSansSC.ttf

Flying Saucer 渲染 PDF 时会内嵌该字体，内网/服务器不需要再额外安装中文字体。

如果想换字体：
  1) 放一个 .ttf 到本目录，修改 application.yml 的 app.pdf-font-path 指向它；
  2) 或直接改成本机绝对路径（例如 C:/Windows/Fonts/simhei.ttf）。
  注意：.ttc 是字体集合，Flying Saucer 不支持；请使用单个 .ttf。

字体解析顺序（PdfExportService）：
  1) app.pdf-font-path（默认 /fonts/NotoSansSC.ttf）
  2) C:/Windows/Fonts/simhei.ttf
  3) C:/Windows/Fonts/msyh.ttc（不支持，仅作为提示）

若都找不到，PDF 仍会生成，但中文可能显示为方框，控制台会打印警告。
