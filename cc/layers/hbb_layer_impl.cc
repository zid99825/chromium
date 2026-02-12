#include "cc/layers/hbb_layer_impl.h"

#include <algorithm>
#include <limits>

#include "base/logging.h"
#include "cc/layers/append_quads_data.h"
#include "cc/trees/effect_node.h"
#include "cc/trees/layer_tree_impl.h"
#include "cc/trees/occlusion.h"
#include "components/viz/common/quads/solid_color_draw_quad.h"

namespace cc {

HbbLayerImpl::HbbLayerImpl(LayerTreeImpl* tree_impl, int id)
    : LayerImpl(tree_impl, id) {
    // SetBackgroundColor(SkColors::kTransparent);
    SetDrawsContent(true);
}

HbbLayerImpl::~HbbLayerImpl() = default;

mojom::LayerType HbbLayerImpl::GetLayerType() const {
  return mojom::LayerType::kHBB;
}

std::unique_ptr<LayerImpl> HbbLayerImpl::CreateLayerImpl(
    LayerTreeImpl* tree_impl) const {
  return HbbLayerImpl::Create(tree_impl, id());
}

void HbbLayerImpl::AppendQuads(const AppendQuadsContext& context,
                               viz::CompositorRenderPass* render_pass,
                               AppendQuadsData* append_quads_data) {
  viz::SharedQuadState* shared_quad_state =
      render_pass->CreateAndAppendSharedQuadState();
   auto* quad = render_pass->CreateAndAppendDrawQuad<viz::SolidColorDrawQuad>();
  SkColor4f color = SkColors::kTransparent;
  gfx::Rect visible_quad_rect = 
        draw_properties().occlusion_in_content_space.GetUnoccludedContentRect(visible_layer_rect());
     
  quad->SetAll(
           shared_quad_state,
           visible_quad_rect,
           visible_quad_rect,
           false,
           color,
           false
      );

  // set it up so we don't need to patch GLRendeer;
  PopulateSharedQuadState(shared_quad_state, contents_opaque());
  // seems not needed for chromium 52
  shared_quad_state->opacity = 1.0;
  shared_quad_state->blend_mode = SkBlendMode::kSrcOver;
}

}  // namespace cc