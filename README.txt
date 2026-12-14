San Ma Pro - FloatingPanelService patch

Replace only:
app/src/main/java/vn/sanmapro/app/FloatingPanelService.java

This adds a Deal SVIP panel with target price, margin, percent filter and a time selector HH:MM:SS.mmm.
The Săn mã tab retains HH:MM:SS scheduling. Both tabs save their settings locally.

Important: this patch implements the UI, saved settings and local time trigger/status only.
It does NOT scan Shopee, apply vouchers, select deals, or place orders.
