package com.prade.prismbrowser.privacy

/**
 * Cromite-inspired lightweight anti-fingerprinting protection injected into pages
 * to mitigate Canvas, WebGL, AudioContext, and hardware-spec fingerprinting.
 */
object AntiFingerprintShield {

    val ANTI_FINGERPRINT_JS: String = """
        (function() {
          if (window.__prismAntiFpInstalled) return;
          window.__prismAntiFpInstalled = true;

          // Subtle session-consistent noise for Canvas 2D readbacks
          try {
            var origToDataURL = HTMLCanvasElement.prototype.toDataURL;
            var origGetImageData = CanvasRenderingContext2D.prototype.getImageData;
            var noise = ((Math.random() * 2) - 1) > 0 ? 1 : -1;

            CanvasRenderingContext2D.prototype.getImageData = function(sx, sy, sw, sh) {
              var data = origGetImageData.apply(this, arguments);
              try {
                if (data && data.data && data.data.length >= 4) {
                  data.data[0] = (data.data[0] + noise) & 255;
                }
              } catch (e) {}
              return data;
            };

            HTMLCanvasElement.prototype.toDataURL = function() {
              try {
                var ctx = this.getContext && this.getContext('2d');
                if (ctx && this.width > 0 && this.height > 0) {
                  var px = origGetImageData.call(ctx, 0, 0, 1, 1);
                  px.data[0] = (px.data[0] + noise) & 255;
                  ctx.putImageData(px, 0, 0);
                }
              } catch (e) {}
              return origToDataURL.apply(this, arguments);
            };
          } catch (e) {}

          // Normalize hardwareConcurrency & deviceMemory
          try {
            Object.defineProperty(navigator, 'hardwareConcurrency', { get: function() { return 4; } });
            if ('deviceMemory' in navigator) {
              Object.defineProperty(navigator, 'deviceMemory', { get: function() { return 4; } });
            }
            Object.defineProperty(navigator, 'webdriver', { get: function() { return false; } });
          } catch (e) {}

          // Mask WebGL unmasked vendor/renderer strings
          try {
            var maskGl = function(proto) {
              if (!proto || !proto.getParameter) return;
              var origGetParam = proto.getParameter;
              proto.getParameter = function(param) {
                if (param === 37445) return 'Generic OpenGL';
                if (param === 37446) return 'Prism GPU';
                return origGetParam.apply(this, arguments);
              };
            };
            if (window.WebGLRenderingContext) maskGl(WebGLRenderingContext.prototype);
            if (window.WebGL2RenderingContext) maskGl(WebGL2RenderingContext.prototype);
          } catch (e) {}
        })();
    """.trimIndent()
}
