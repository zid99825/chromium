#ifndef CC_LAYERS_HBB_LAYER_IMPL_H_
#define CC_LAYERS_HBB_LAYER_IMPL_H_

#include <memory>

#include "base/memory/ptr_util.h"
#include "cc/cc_export.h"
#include "cc/layers/layer_impl.h"

namespace cc {

class CC_EXPORT HbbLayerImpl : public LayerImpl {
 public:
  static std::unique_ptr<HbbLayerImpl> Create(LayerTreeImpl* tree_impl,
                                                     int id) {
    return base::WrapUnique(new HbbLayerImpl(tree_impl, id));
  }

  HbbLayerImpl(const HbbLayerImpl&) = delete;
  HbbLayerImpl& operator=(const HbbLayerImpl&) = delete;

  ~HbbLayerImpl() override;

  mojom::LayerType GetLayerType() const override;

  // LayerImpl overrides.
  std::unique_ptr<LayerImpl> CreateLayerImpl(
      LayerTreeImpl* tree_impl) const override;
  void AppendQuads(const AppendQuadsContext& context,
                   viz::CompositorRenderPass* render_pass,
                   AppendQuadsData* append_quads_data) override;

 protected:
  HbbLayerImpl(LayerTreeImpl* tree_impl, int id);

};

}  // namespace cc

#endif  // CC_LAYERS_HBB_LAYER_IMPL_H_