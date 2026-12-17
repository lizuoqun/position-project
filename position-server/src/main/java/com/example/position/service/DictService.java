package com.example.position.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.position.common.BusinessException;
import com.example.position.common.PageResult;
import com.example.position.dto.DictDataQuery;
import com.example.position.dto.DictDataSaveRequest;
import com.example.position.dto.DictTypeQuery;
import com.example.position.dto.DictTypeSaveRequest;
import com.example.position.entity.SysDictData;
import com.example.position.entity.SysDictType;
import com.example.position.mapper.SysDictDataMapper;
import com.example.position.mapper.SysDictTypeMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 数据字典服务：字典类型 + 字典项的增删改查
 */
@Service
@RequiredArgsConstructor
public class DictService {

    private final SysDictTypeMapper dictTypeMapper;
    private final SysDictDataMapper dictDataMapper;

    // ------------------------------------------------------------------
    // 字典类型
    // ------------------------------------------------------------------

    /** 分页查询字典类型 */
    public PageResult<SysDictType> pageTypes(DictTypeQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<SysDictType> wrapper = new LambdaQueryWrapper<SysDictType>()
                .like(StringUtils.hasText(query.getDictName()), SysDictType::getDictName, query.getDictName())
                .like(StringUtils.hasText(query.getDictType()), SysDictType::getDictType, query.getDictType())
                .eq(query.getStatus() != null, SysDictType::getStatus, query.getStatus())
                .orderByAsc(SysDictType::getId);

        return PageResult.of(dictTypeMapper.selectPage(new Page<>(pageNum, pageSize), wrapper));
    }

    /** 查询全部字典类型（供左侧列表、下拉框使用，含停用项） */
    public List<SysDictType> listAllTypes() {
        return dictTypeMapper.selectList(new LambdaQueryWrapper<SysDictType>().orderByAsc(SysDictType::getId));
    }

    /** 根据 ID 查询字典类型 */
    public SysDictType getType(Long id) {
        SysDictType type = dictTypeMapper.selectById(id);
        if (type == null) {
            throw new BusinessException(404, "字典类型不存在");
        }
        return type;
    }

    /** 新增或修改字典类型；修改标识时级联更新其下所有字典项 */
    @Transactional(rollbackFor = Exception.class)
    public void saveType(DictTypeSaveRequest req) {
        String dictType = req.getDictType().trim();
        String dictName = req.getDictName().trim();
        int status = req.getStatus() == null ? 1 : req.getStatus();

        Long duplicated = dictTypeMapper.selectCount(new LambdaQueryWrapper<SysDictType>()
                .eq(SysDictType::getDictType, dictType)
                .ne(req.getId() != null, SysDictType::getId, req.getId()));
        if (duplicated != null && duplicated > 0) {
            throw new BusinessException("字典类型标识已存在：" + dictType);
        }

        if (req.getId() == null) {
            SysDictType entity = new SysDictType();
            entity.setDictName(dictName);
            entity.setDictType(dictType);
            entity.setStatus(status);
            entity.setRemark(req.getRemark());
            dictTypeMapper.insert(entity);
            return;
        }

        SysDictType old = getType(req.getId());
        // 类型标识被修改时，字典数据表的 dict_type 需同步，否则字典项会"悬空"
        if (!old.getDictType().equals(dictType)) {
            dictDataMapper.update(null, new LambdaUpdateWrapper<SysDictData>()
                    .eq(SysDictData::getDictType, old.getDictType())
                    .set(SysDictData::getDictType, dictType));
        }

        SysDictType entity = new SysDictType();
        entity.setId(req.getId());
        entity.setDictName(dictName);
        entity.setDictType(dictType);
        entity.setStatus(status);
        entity.setRemark(req.getRemark());
        dictTypeMapper.updateById(entity);
    }

    /** 删除字典类型；若其下仍有字典项则拒绝删除 */
    @Transactional(rollbackFor = Exception.class)
    public void deleteType(Long id) {
        SysDictType type = getType(id);
        Long count = dictDataMapper.selectCount(new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, type.getDictType()));
        if (count != null && count > 0) {
            throw new BusinessException("该字典下还有 " + count + " 个字典项，请先删除字典项");
        }
        dictTypeMapper.deleteById(id);
    }

    // ------------------------------------------------------------------
    // 字典数据
    // ------------------------------------------------------------------

    /** 分页查询字典数据 */
    public PageResult<SysDictData> pageDatas(DictDataQuery query) {
        long pageNum = Math.max(query.getPageNum(), 1);
        long pageSize = normalizePageSize(query.getPageSize());

        LambdaQueryWrapper<SysDictData> wrapper = new LambdaQueryWrapper<SysDictData>()
                .eq(StringUtils.hasText(query.getDictType()), SysDictData::getDictType, query.getDictType())
                .like(StringUtils.hasText(query.getDictLabel()), SysDictData::getDictLabel, query.getDictLabel())
                .like(StringUtils.hasText(query.getDictValue()), SysDictData::getDictValue, query.getDictValue())
                .eq(query.getStatus() != null, SysDictData::getStatus, query.getStatus())
                .orderByAsc(SysDictData::getDictSort)
                .orderByAsc(SysDictData::getId);

        return PageResult.of(dictDataMapper.selectPage(new Page<>(pageNum, pageSize), wrapper));
    }

    /** 按字典类型查询启用的字典项（供前端回显） */
    public List<SysDictData> listEnabledByType(String dictType) {
        if (!StringUtils.hasText(dictType)) {
            return List.of();
        }
        return dictDataMapper.selectList(new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, dictType.trim())
                .eq(SysDictData::getStatus, 1)
                .orderByAsc(SysDictData::getDictSort)
                .orderByAsc(SysDictData::getId));
    }

    /** 根据 ID 查询字典数据 */
    public SysDictData getData(Long id) {
        SysDictData data = dictDataMapper.selectById(id);
        if (data == null) {
            throw new BusinessException(404, "字典项不存在");
        }
        return data;
    }

    /** 新增或修改字典项 */
    @Transactional(rollbackFor = Exception.class)
    public void saveData(DictDataSaveRequest req) {
        String dictType = req.getDictType().trim();
        String dictValue = req.getDictValue().trim();
        String dictLabel = req.getDictLabel().trim();

        Long typeCount = dictTypeMapper.selectCount(new LambdaQueryWrapper<SysDictType>()
                .eq(SysDictType::getDictType, dictType));
        if (typeCount == null || typeCount == 0) {
            throw new BusinessException("字典类型不存在：" + dictType);
        }

        Long duplicated = dictDataMapper.selectCount(new LambdaQueryWrapper<SysDictData>()
                .eq(SysDictData::getDictType, dictType)
                .eq(SysDictData::getDictValue, dictValue)
                .ne(req.getId() != null, SysDictData::getId, req.getId()));
        if (duplicated != null && duplicated > 0) {
            throw new BusinessException("该字典下已存在字典值：" + dictValue);
        }

        SysDictData entity = new SysDictData();
        entity.setId(req.getId());
        entity.setDictType(dictType);
        entity.setDictValue(dictValue);
        entity.setDictLabel(dictLabel);
        entity.setDictSort(req.getDictSort() == null ? 0 : req.getDictSort());
        entity.setCssClass(req.getCssClass());
        entity.setIsDefault(req.getIsDefault() == null ? 0 : req.getIsDefault());
        entity.setStatus(req.getStatus() == null ? 1 : req.getStatus());
        entity.setRemark(req.getRemark());

        if (req.getId() == null) {
            dictDataMapper.insert(entity);
        } else {
            getData(req.getId());
            dictDataMapper.updateById(entity);
        }
    }

    /** 删除字典项 */
    public void deleteData(Long id) {
        getData(id);
        dictDataMapper.deleteById(id);
    }

    private long normalizePageSize(long pageSize) {
        if (pageSize < 1) {
            return 10;
        }
        return Math.min(pageSize, 100);
    }
}
