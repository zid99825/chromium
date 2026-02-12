#ifndef CC_LAYERS_HBB_LAYER_H_
#define CC_LAYERS_HBB_LAYER_H_

#include <memory>

#include "cc/cc_export.h"
#include "cc/layers/layer.h"

namespace cc {

class CC_EXPORT HbbLayer : public Layer {
 public:
  static scoped_refptr<HbbLayer> Create();

  HbbLayer(const HbbLayer&) = delete;
  HbbLayer& operator=(const HbbLayer&) = delete;

  std::unique_ptr<LayerImpl> CreateLayerImpl(
      LayerTreeImpl* tree_impl) const override;

 protected:
  HbbLayer();

 private:
  ~HbbLayer() override;
};
}


#endif //CC_LAYERS_HBB_LAYER_H_