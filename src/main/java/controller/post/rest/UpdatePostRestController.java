package controller.post.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import domain.Post;
import domain.PostImage;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.Part;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import service.PostManager;
import service.exception.BadRequestException;
import service.exception.MethodNotAllowedException;

public class UpdatePostRestController implements Controller {

    private static final Logger log = LoggerFactory.getLogger(UpdatePostRestController.class);

    private static final long MAX_IMAGE_SIZE = 5 * 1024 * 1024;

    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {

        if (request.getMethod().equals("PUT")) {

            String postId = (String) request.getAttribute("postId");

            String userId = UserSessionUtils.getCurrentUserId(request);

            Post post = new Post();

            post.setPostId(JsonUtils.parseId(postId));
            post.setWriterId(userId);
            post.setCategoryId(JsonUtils.parseId(request.getParameter("categoryId")));
            post.setTitle(request.getParameter("title"));
            post.setSubject(request.getParameter("subject"));
            post.setDescription(request.getParameter("description"));
            post.setPrice(parsePrice(request.getParameter("price")));
            post.setAvailable(request.getParameter("available"));
            post.setAvailableTime(request.getParameter("availableTime"));

            String[] safeZoneIds = request.getParameterValues("safeZoneIds");
            if (safeZoneIds != null) {
                List<Long> zoneIds = new ArrayList<Long>();
                for (String safeZoneId : safeZoneIds) {
                    zoneIds.add(JsonUtils.parseId(safeZoneId));
                }
                post.setSafeZoneIds(zoneIds);
            }

            List<Part> photos = new ArrayList<>();

            for (Part part : request.getParts()) {
                if (part.getName().equals("photos") && part.getSize() > 0) {
                    photos.add(part);
                }
            }

            if (photos.isEmpty() || photos.size() > PostManager.MAX_PHOTO_COUNT) {
                throw new BadRequestException("사진은 1~10장 올려 주세요");
            }

            List<PostImage> images = new ArrayList<>();

            for (Part part : photos) {

                if (part.getSize() > MAX_IMAGE_SIZE) {
                    throw new BadRequestException("사진은 한 장당 5MB 이하로 올려 주세요");
                }

                String contentType = part.getContentType();

                String extension = getImageExtension(contentType);

                if (extension == null) {
                    throw new BadRequestException("JPG, PNG, GIF, WEBP 사진만 올릴 수 있어요");
                }

                String fileName = UUID.randomUUID().toString() + extension;

                PostImage image = new PostImage();

                image.setUrl("/uploads/post/" + fileName);
                image.setContentType(contentType);

                try (InputStream input = part.getInputStream()) {
                    image.setImageData(input.readAllBytes());
                }

                images.add(image);
            }

            post.setImages(images);

            PostManager.getInstance().updatePost(post);

            log.debug("Update Post : {}", post.getPostId());

            Map<String, Object> result = new LinkedHashMap<>();

            result.put("id", JsonUtils.toId(post.getPostId()));

            request.setAttribute("result", result);

            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }

    private Integer parsePrice(String value) throws BadRequestException {

        if (value == null || value.isBlank()) {
            throw new BadRequestException("가격을 입력해 주세요");
        }

        try {
            return Integer.valueOf(value);
        } catch (NumberFormatException e) {
            throw new BadRequestException("가격이 올바르지 않아요");
        }
    }

    private String getImageExtension(String contentType) {

        if (contentType == null) {
            return null;
        }

        return switch (contentType) {
            case "image/jpeg" -> ".jpg";
            case "image/png" -> ".png";
            case "image/gif" -> ".gif";
            case "image/webp" -> ".webp";
            default -> null;
        };
    }
}
