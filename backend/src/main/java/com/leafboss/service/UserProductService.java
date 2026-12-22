package com.leafboss.service;

import com.leafboss.entity.UserProduct;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.leafboss.dto.UserProductDTO;

public interface UserProductService extends IService<UserProduct> {

    IPage<UserProductDTO> getUserProductListWithDetails(Page<UserProduct> pageParam, String keyword, Integer status, String userId);

    IPage<UserProductDTO> getUserProductListWithDetails(Page<UserProduct> pageParam, String keyword, Integer status, String userId, Integer specId);

    UserProduct findByCardKey(String cardKey);

    boolean revoke(Integer id);

    boolean restore(Integer id);

    boolean deleteWithCardReset(Integer id);

    /**
     * 是否持有有效的 BOSS 产品授权（状态正常且未过期）
     */
    boolean hasBossProduct(String userId);
}
