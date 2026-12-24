package com.tshh.classCore.material.controller;


import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.MediaType;
import com.tshh.classCore.material.entity.dto.MaterialDtos.*;
import com.tshh.classCore.material.entity.Material;
import com.tshh.classCore.material.service.MaterialService;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.RestController;


import com.tshh.classCore.common.entity.PageEntity;
import cn.dev33.satoken.util.SaResult;
import jakarta.validation.Valid;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDateTime;

/**
 * 资料接口契约；实现时需校验课程范围、文件策略和下载权限。
 */
@Tag(name = "课程资料", description = "课程资料上传、可见性、下载、预览、替换与删除")
@RestController
@RequiredArgsConstructor
public class MaterialController {
    private final MaterialService materialService;


    @GetMapping("/courses/{courseId}/materials")
    public SaResult materials(@PathVariable("courseId") String courseId,
                                           @Valid @ModelAttribute PageEntity<?> pageBean) {
        return materialService.materials(courseId, pageBean.getPageNum(), pageBean.getPageSize());
    }

    @PostMapping(value = "/courses/{courseId}/materials", consumes = "multipart/form-data")
    public SaResult upload(@PathVariable("courseId") String courseId, @RequestPart("file") MultipartFile file,
                      @RequestParam("name") String name, @RequestParam("visibility") String visibility,
                      @RequestParam("downloadable") Boolean downloadable) {
        return materialService.upload(courseId, file, name, visibility, downloadable);
    }

    @PutMapping(value = "/materials/{materialId}", consumes = MediaType.APPLICATION_JSON_VALUE)
    public SaResult update(@PathVariable("materialId") String materialId, @RequestBody Material request) {
        return materialService.update(materialId, request);
    }

    @PutMapping(value = "/materials/{materialId}/file", consumes = "multipart/form-data")
    public SaResult replace(@PathVariable("materialId") String materialId, @RequestPart("file") MultipartFile file) {
        return materialService.replace(materialId, file);
    }

    @DeleteMapping("/materials/{materialId}")
    public SaResult delete(@PathVariable("materialId") String materialId) {
        return materialService.delete(materialId);
    }

    @GetMapping("/materials/{materialId}/download")
    public ResponseEntity<Resource> download(@PathVariable("materialId") String materialId) {
        return materialService.download(materialId);
    }

    @GetMapping("/materials/{materialId}/preview")
    public ResponseEntity<Resource> preview(@PathVariable("materialId") String materialId) {
        return materialService.preview(materialId);
    }
}
