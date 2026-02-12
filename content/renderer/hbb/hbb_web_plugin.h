#ifndef ANDROID_WEBVIEW_RENDERER_PLUGIN_HBB_WEB_PLUGIN_H
#define ANDROID_WEBVIEW_RENDERER_PLUGIN_HBB_WEB_PLUGIN_H

#include "cc/layers/hbb_layer.h"
#include "ui/base/cursor/mojom/cursor_type.mojom-shared.h"
#include "third_party/blink/public/web/web_plugin.h"
#include "third_party/blink/public/web/web_plugin_container.h"
#include "third_party/blink/public/web/web_plugin_params.h"
#include "third_party/blink/public/web/web_print_params.h"
#include "ui/base/cursor/mojom/cursor_type.mojom-shared.h"
#include "ui/gfx/geometry/rect.h"

namespace cc {
class PaintCanvas;
}

namespace blink {
class WebAssociatedURLLoader;
class WebInputEvent;
class WebURL;
class WebURLRequest;
struct WebAssociatedURLLoaderOptions;
struct WebPrintPresetOptions;
}  // namespace blink

namespace gfx {
class PointF;
class Range;
}  // namespace gfx

namespace content {
class HBBWebPlugin : public blink::WebPlugin {
 public:
  explicit HBBWebPlugin(const blink::WebPluginParams&);

  // WebPlugin methods:
  bool Initialize(blink::WebPluginContainer*) override;
  void Destroy() override;
  bool CanProcessDrag() const override;
  void UpdateAllLifecyclePhases(blink::DocumentUpdateReason) override {}
  void Paint(cc::PaintCanvas*, const gfx::Rect&) override;
  void UpdateGeometry(const gfx::Rect& client_rect,
                      const gfx::Rect& clip_rect,
                      const gfx::Rect& window_clip_rect,
                      bool is_visible) override {}
  void UpdateFocus(bool, blink::mojom::FocusType) override {}
  void UpdateVisibility(bool) override {}
  blink::WebInputEventResult HandleInputEvent(const blink::WebCoalescedInputEvent&,
                                       ui::Cursor*) override;
  bool HandleDragStatusUpdate(blink::WebDragStatus,
                              const blink::WebDragData&,
                              blink::DragOperationsMask,
                              const gfx::PointF& position,
                              const gfx::PointF& screen_position) override;
    void DidReceiveResponse(const blink::WebURLResponse&) override {}
  void DidReceiveData(base::span<const char> data) override {}
  void DidFinishLoading() override {}
  void DidFailLoading(const blink::WebURLError&) override {}
  bool IsErrorPlaceholder() override;

 protected:
  ~HBBWebPlugin() override;

  RAW_PTR_EXCLUSION blink::WebPluginContainer* Container() const override;

 private:
  RAW_PTR_EXCLUSION blink::WebPluginContainer* container_;
  scoped_refptr<cc::HbbLayer> hbb_layer_;
};
} //namespace content

#endif  // ANDROID_WEBVIEW_RENDERER_PLUGIN_HBB_WEB_PLUGIN_H