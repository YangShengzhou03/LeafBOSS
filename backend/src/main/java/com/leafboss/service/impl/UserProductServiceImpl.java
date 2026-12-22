package com.leafboss.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.leafboss.dto.UserProductDTO;
import com.leafboss.entity.CardKey;
import com.leafboss.entity.Product;
import com.leafboss.entity.Specification;
import com.leafboss.entity.User;
import com.leafboss.entity.UserProduct;
import com.leafboss.mapper.CardKeyMapper;
import com.leafboss.mapper.ProductMapper;
import com.leafboss.mapper.SpecificationMapper;
import com.leafboss.mapper.UserMapper;
import com.leafboss.mapper.UserProductMapper;
import com.leafboss.service.UserProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class UserProductServiceImpl extends ServiceImpl<UserProductMapper, UserProduct> implements UserProductService {

    @Autowired
    private UserMapper userMapper;

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private SpecificationMapper specificationMapper;

    @Autowired
    private CardKeyMapper cardKeyMapper;

    @Override
    public UserProduct findByCardKey(String cardKey) {
        QueryWrapper<UserProduct> wrapper = new QueryWrapper<>();
        wrapper.eq("card_key", cardKey);
        return getOne(wrapper);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean revoke(Integer id) {
        UserProduct existing = getById(id);
        if (existing == null) {
            return false;
        }
        existing.setStatus(0);
        boolean updated = updateById(existing);
        if (updated) {
            updateCardStatus(existing.getCardKey(), "已吊销", false);
        }
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean restore(Integer id) {
        UserProduct existing = getById(id);
        if (existing == null) {
            return false;
        }
        existing.setStatus(1);
        boolean updated = updateById(existing);
        if (updated) {
            updateCardStatus(existing.getCardKey(), "已使用", false);
        }
        return updated;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteWithCardReset(Integer id) {
        UserProduct existing = getById(id);
        if (existing == null) {
            return false;
        }
        updateCardStatus(existing.getCardKey(), "未使用", true);
        return removeById(id);
    }

    private void updateCardStatus(String cardKey, String status, boolean resetActivation) {
        if (cardKey == null) {
            return;
        }
        UpdateWrapper<CardKey> wrapper = new UpdateWrapper<>();
        wrapper.eq("card_key", cardKey).set("status", status);
        if (resetActivation) {
            // UpdateWrapper 才能把字段显式置为 NULL
            wrapper.set("user_email", null)
                   .set("activate_time", null)
                   .set("expire_time", null);
        }
        cardKeyMapper.update(null, wrapper);
    }

    @Override
    public IPage<UserProductDTO> getUserProductListWithDetails(Page<UserProduct> pageParam, String keyword, Integer status, String userId) {
        return getUserProductListWithDetails(pageParam, keyword, status, userId, null);
    }

    @Override
    public IPage<UserProductDTO> getUserProductListWithDetails(Page<UserProduct> pageParam, String keyword, Integer status, String userId, Integer specId) {
        QueryWrapper<UserProduct> wrapper = new QueryWrapper<>();

        if (userId != null) {
            wrapper.eq("user_id", userId);
        }

        if (status != null) {
            wrapper.eq("status", status);
        }

        if (specId != null) {
            wrapper.eq("spec_id", specId);
        }

        if (keyword != null && !keyword.trim().isEmpty()) {
            String kw = keyword.trim();
            wrapper.and(w -> w
                .apply("user_id IN (SELECT id FROM users WHERE email LIKE {0} OR username LIKE {0})", "%" + kw + "%")
            );
        }

        wrapper.orderByDesc("created_at");

        Page<UserProduct> page = baseMapper.selectPage(pageParam, wrapper);
        List<UserProduct> records = page.getRecords();

        Page<UserProductDTO> resultPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        if (records.isEmpty()) {
            resultPage.setRecords(new java.util.ArrayList<>());
            return resultPage;
        }

        // 批量获取关联信息，避免 N+1
        Map<String, User> userMap = new HashMap<>();
        List<String> userIds = records.stream()
                .map(UserProduct::getUserId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!userIds.isEmpty()) {
            userMap = userMapper.selectBatchIds(userIds).stream()
                    .collect(Collectors.toMap(User::getId, u -> u));
        }

        Map<Integer, Product> productMap = new HashMap<>();
        List<Integer> productIds = records.stream()
                .map(UserProduct::getProductId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!productIds.isEmpty()) {
            productMap = productMapper.selectBatchIds(productIds).stream()
                    .collect(Collectors.toMap(Product::getId, p -> p));
        }

        Map<Integer, Specification> specMap = new HashMap<>();
        List<Integer> specIds = records.stream()
                .map(UserProduct::getSpecId)
                .filter(java.util.Objects::nonNull)
                .distinct()
                .collect(Collectors.toList());
        if (!specIds.isEmpty()) {
            specMap = specificationMapper.selectBatchIds(specIds).stream()
                    .collect(Collectors.toMap(Specification::getId, s -> s));
        }

        Map<String, User> finalUserMap = userMap;
        Map<Integer, Product> finalProductMap = productMap;
        Map<Integer, Specification> finalSpecMap = specMap;

        List<UserProductDTO> dtoList = records.stream().map(up -> {
            UserProductDTO dto = new UserProductDTO();
            dto.setId(up.getId());
            dto.setUserId(up.getUserId());
            dto.setProductId(up.getProductId());
            dto.setSpecId(up.getSpecId());
            dto.setCardKey(up.getCardKey());
            dto.setActivatedAt(up.getActivatedAt());
            dto.setExpiresAt(up.getExpiresAt());
            dto.setStatus(up.getStatus());
            dto.setCreatedAt(up.getCreatedAt());

            User user = finalUserMap.get(up.getUserId());
            if (user != null) {
                dto.setUsername(user.getUsername());
                dto.setEmail(user.getEmail());
            }

            Product product = finalProductMap.get(up.getProductId());
            if (product != null) {
                dto.setProductName(product.getName());
            }

            Specification spec = finalSpecMap.get(up.getSpecId());
            if (spec != null) {
                dto.setSpecName(spec.getName());
                dto.setValidDays(spec.getValidDays());
            }
            // 无规格时，从授权/到期时间反算天数
            if (dto.getValidDays() == null && up.getCreatedAt() != null && up.getExpiresAt() != null) {
                dto.setValidDays((int) java.time.temporal.ChronoUnit.DAYS.between(
                        up.getCreatedAt().toLocalDate(), up.getExpiresAt().toLocalDate()));
            }

            return dto;
        }).collect(Collectors.toList());

        resultPage.setRecords(dtoList);
        return resultPage;
    }

    @Override
    public boolean hasBossProduct(String userId) {
        if (userId == null || userId.trim().isEmpty()) {
            return false;
        }
        Long count = baseMapper.selectCount(
                new QueryWrapper<UserProduct>()
                        .eq("user_id", userId)
                        .eq("status", 1)
                        .apply("product_id IN (SELECT id FROM products WHERE name = 'BOSS')")
                        .and(w -> w.isNull("expires_at")
                                .or().gt("expires_at", LocalDateTime.now())));
        return count != null && count > 0;
    }
}
