package com.example.position.controller;

import com.example.position.common.PageResult;
import com.example.position.common.Result;
import com.example.position.dto.DictDataQuery;
import com.example.position.dto.DictDataSaveRequest;
import com.example.position.dto.DictTypeQuery;
import com.example.position.dto.DictTypeSaveRequest;
import com.example.position.entity.SysDictData;
import com.example.position.entity.SysDictType;
import com.example.position.service.DictService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 数据字典接口
 * <p>管理端：/dict/type 与 /dict/data 的增删改查</p>
 * <p>业务端：/dict/{dictType} 按类型取启用的字典项，供前端状态回显</p>
 */
@RestController
@RequestMapping("/dict")
@RequiredArgsConstructor
public class DictController {

    private final DictService dictService;

    // ------------------------------------------------------------------
    // 字典类型（管理端）
    // ------------------------------------------------------------------

    /** 分页查询字典类型 */
    @GetMapping("/type")
    public Result<PageResult<SysDictType>> pageTypes(DictTypeQuery query) {
        return Result.ok(dictService.pageTypes(query));
    }

    /** 查询全部字典类型（含停用，供左侧列表/下拉框） */
    @GetMapping("/type/all")
    public Result<List<SysDictType>> listAllTypes() {
        return Result.ok(dictService.listAllTypes());
    }

    /** 字典类型详情 */
    @GetMapping("/type/{id}")
    public Result<SysDictType> getType(@PathVariable Long id) {
        return Result.ok(dictService.getType(id));
    }

    /** 新增字典类型 */
    @PostMapping("/type")
    public Result<Void> createType(@Valid @RequestBody DictTypeSaveRequest request) {
        request.setId(null);
        dictService.saveType(request);
        return Result.ok();
    }

    /** 修改字典类型 */
    @PutMapping("/type/{id}")
    public Result<Void> updateType(@PathVariable Long id, @Valid @RequestBody DictTypeSaveRequest request) {
        request.setId(id);
        dictService.saveType(request);
        return Result.ok();
    }

    /** 删除字典类型（其下有字典项时拒绝删除） */
    @DeleteMapping("/type/{id}")
    public Result<Void> deleteType(@PathVariable Long id) {
        dictService.deleteType(id);
        return Result.ok();
    }

    // ------------------------------------------------------------------
    // 字典数据（管理端）
    // ------------------------------------------------------------------

    /** 分页查询字典数据 */
    @GetMapping("/data")
    public Result<PageResult<SysDictData>> pageDatas(DictDataQuery query) {
        return Result.ok(dictService.pageDatas(query));
    }

    /** 字典数据详情 */
    @GetMapping("/data/{id}")
    public Result<SysDictData> getData(@PathVariable Long id) {
        return Result.ok(dictService.getData(id));
    }

    /** 新增字典项 */
    @PostMapping("/data")
    public Result<Void> createData(@Valid @RequestBody DictDataSaveRequest request) {
        request.setId(null);
        dictService.saveData(request);
        return Result.ok();
    }

    /** 修改字典项 */
    @PutMapping("/data/{id}")
    public Result<Void> updateData(@PathVariable Long id, @Valid @RequestBody DictDataSaveRequest request) {
        request.setId(id);
        dictService.saveData(request);
        return Result.ok();
    }

    /** 删除字典项 */
    @DeleteMapping("/data/{id}")
    public Result<Void> deleteData(@PathVariable Long id) {
        dictService.deleteData(id);
        return Result.ok();
    }

    // ------------------------------------------------------------------
    // 业务端：按类型取字典项
    // ------------------------------------------------------------------

    /** 按字典类型标识取启用的字典项（兼容已有前端 dictApi.getByType） */
    @GetMapping("/{dictType}")
    public Result<List<SysDictData>> listByType(@PathVariable String dictType) {
        return Result.ok(dictService.listEnabledByType(dictType));
    }
}
