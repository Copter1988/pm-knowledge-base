网页字体（内网自托管）
====================

这些 woff2 文件只用于网页显示，不参与 PDF 渲染；PDF 中文字体在
`src/main/resources/fonts/NotoSansSC.ttf`。

来源与许可：
- IBM Plex Sans（latin 400/500/600/700）— @fontsource/ibm-plex-sans，SIL Open Font License 1.1
- Noto Sans SC（chinese-simplified 400/500/600/700）— @fontsource/noto-sans-sc，SIL Open Font License 1.1
- Source Code Pro（latin 400/500）— @fontsource/source-code-pro，SIL Open Font License 1.1

打包目的：实验室/内网无法访问 Google Fonts 时，页面仍能使用设计要求的
IBM Plex Sans + 中文无衬线字体，不依赖外部 CDN。
