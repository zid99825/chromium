#include "content/renderer/hbb/hbb_web_plugin.h"

#include "base/logging.h"
#include "cc/paint/paint_canvas.h"
#include "third_party/blink/public/web/web_plugin_container.h"
#include "third_party/blink/public/web/web_plugin_params.h"
#include "third_party/skia/include/core/SkRect.h"
#include "ui/gfx/geometry/rect.h"
#include "ui/gfx/geometry/skia_conversions.h"


namespace content {
HBBWebPlugin::HBBWebPlugin(const blink::WebPluginParams& params) {
  // LOG(INFO) << "HBBWebPlugin ctor";
}

HBBWebPlugin::~HBBWebPlugin() = default;

bool HBBWebPlugin::Initialize(blink::WebPluginContainer* container) {
  // LOG(INFO) << "HBBWebPlugin Initialize";
  container_ = container;
  hbb_layer_ = cc::HbbLayer::Create();
  if (hbb_layer_) {
    container_->SetCcLayer(hbb_layer_.get());
  }
  return true;
}

void HBBWebPlugin::Paint(cc::PaintCanvas* canvas, const gfx::Rect& rect) {
  // LOG(INFO) << "HBBWebPlugin Paint " << rect.ToString();
  canvas->clear(SkColors::kTransparent);
  SkRect skRect = gfx::RectToSkRect(rect);
  cc::PaintFlags flags;
  flags.setBlendMode(SkBlendMode::kSrc);
  flags.setColor(SkColors::kTransparent);
  canvas->drawRect(skRect, flags);
}

void HBBWebPlugin::Destroy() {
  if(hbb_layer_) {
    container_->SetCcLayer(nullptr);
    hbb_layer_ = nullptr;
  }
  container_ = nullptr;
  delete this;
}

bool HBBWebPlugin::CanProcessDrag() const {
  return false;
}

blink::WebInputEventResult HBBWebPlugin::HandleInputEvent(const blink::WebCoalescedInputEvent&,ui::Cursor*) {
  return blink::WebInputEventResult::kNotHandled;
}

bool HBBWebPlugin::HandleDragStatusUpdate(blink::WebDragStatus,
                              const blink::WebDragData&,
                              blink::DragOperationsMask,
                              const gfx::PointF& position,
                              const gfx::PointF& screen_position) {

  return false;
}

bool HBBWebPlugin::IsErrorPlaceholder() {
  return false;
}

blink::WebPluginContainer* HBBWebPlugin::Container() const {
  return container_;
}

} //namespace content