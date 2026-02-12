#include "cc/layers/hbb_layer.h"

#include <memory>

#include "cc/layers/hbb_layer_impl.h"
#include "third_party/skia/include/core/SkPictureRecorder.h"

namespace cc {

std::unique_ptr<LayerImpl> HbbLayer::CreateLayerImpl(
    LayerTreeImpl* tree_impl) const {
  return HbbLayerImpl::Create(tree_impl, id());
}

scoped_refptr<HbbLayer> HbbLayer::Create() {
  return base::WrapRefCounted(new HbbLayer());
}

HbbLayer::HbbLayer() = default;

HbbLayer::~HbbLayer() = default;


}  // namespace cc