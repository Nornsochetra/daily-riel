package com.dailyriel.api.favourite.controller;

import com.dailyriel.api.favourite.payload.*;
import com.dailyriel.api.favourite.service.FavouriteService;
import com.dailyriel.common.annotation.ApiId;
import com.dailyriel.common.api.*;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.security.Principal;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/favourites")
@Tag(name = "Expense favourites")
@SecurityRequirement(name = "bearer")
@RequiredArgsConstructor
public class FavouriteController extends BaseController {
    private final FavouriteService favourites;
    public record OrderRequest(@NotNull List<@NotNull @Positive Long> ids) {}

    @ApiId("FAV-0100") @GetMapping
    public ResponseEntity<ApiResponse<List<FavouriteResponse>>> list(Principal user) { return ok(favourites.list(user.getName())); }

    @ApiId("FAV-0200") @PostMapping
    public ResponseEntity<ApiResponse<FavouriteResponse>> add(Principal user, @RequestBody @Valid FavouriteRequest request) {
        return created(favourites.save(user.getName(), null, request));
    }
    @ApiId("FAV-0300") @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<FavouriteResponse>> edit(Principal user, @PathVariable long id, @RequestBody @Valid FavouriteRequest request) {
        return ok(favourites.save(user.getName(), id, request));
    }
    @ApiId("FAV-0400") @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<EmptyJsonResponse>> remove(Principal user, @PathVariable long id) {
        favourites.remove(user.getName(), id);
        return noContent();
    }
    @ApiId("FAV-0500") @PutMapping("/order")
    public ResponseEntity<ApiResponse<List<FavouriteResponse>>> reorder(Principal user, @RequestBody @Valid OrderRequest order) {
        return ok(favourites.reorder(user.getName(), order.ids()));
    }
}
