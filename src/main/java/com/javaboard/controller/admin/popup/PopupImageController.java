package com.javaboard.controller.admin.popup;

import com.javaboard.controller.support.PublicImageResponses;
import com.javaboard.domain.security.AdminRoles;
import com.javaboard.dto.editor.UploadedImage;
import com.javaboard.security.menu.AdminMenu;
import com.javaboard.service.popup.PopupAdminService;
import com.javaboard.service.popup.PopupImageService;
import com.javaboard.service.popup.PopupImageStore;
import io.swagger.v3.oas.annotations.Hidden;
import org.springframework.core.io.Resource;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Images of the popup form's web editor: uploaded with the form's CSRF token and shown back to the editor. */
@AdminMenu(PopupAdminService.MENU)
@Hidden
@RestController
@PreAuthorize(AdminRoles.HAS_ADMIN_ROLE)
public class PopupImageController {

    private final PopupImageService images;
    private final PopupImageStore store;

    public PopupImageController(PopupImageService images, PopupImageStore store) {
        this.images = images;
        this.store = store;
    }

    @PostMapping(PopupImageService.ADMIN_URL)
    public UploadedImage upload(@RequestParam(name = "file", required = false) MultipartFile file) {
        return images.upload(file);
    }

    @GetMapping(PopupImageService.ADMIN_URL + "/{id}")
    public ResponseEntity<Resource> image(@PathVariable Long id) {
        return images.storedName(id).map(name -> PublicImageResponses.of(store, name))
                .orElseGet(() -> ResponseEntity.notFound().build());
    }
}
