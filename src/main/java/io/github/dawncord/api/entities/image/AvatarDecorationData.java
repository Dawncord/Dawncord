package io.github.dawncord.api.entities.image;

import com.fasterxml.jackson.databind.JsonNode;
import io.github.dawncord.api.utils.LazyLoader;

/**
 * The asset and SKU of a Discord avatar decoration.
 */
public class AvatarDecorationData {
    private final LazyLoader loader;
    private String asset;
    private String skuId;

    /**
     * Creates a decoration from its nested object in the Discord payload.
     *
     * @param data the avatar decoration data
     */
    public AvatarDecorationData(JsonNode data) {
        loader = new LazyLoader(data);
    }

    /**
     * Returns the asset used to render the decoration.
     *
     * @return the decoration asset hash
     */
    public String getAsset() {
        asset = loader.loadString(asset, "asset");
        return asset;
    }

    /**
     * Returns the SKU identifier of the decoration.
     *
     * @return the SKU snowflake as a string
     */
    public String getSkuId() {
        skuId = loader.loadString(skuId, "sku_id");
        return skuId;
    }
}
