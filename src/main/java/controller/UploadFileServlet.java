package controller;

import domain.PostImage;
import jakarta.servlet.http.HttpServlet;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.SQLException;
import persistence.dao.PostImageDAO;

public class UploadFileServlet extends HttpServlet {

    private static final long serialVersionUID = 1L;

    private final PostImageDAO postImageDAO = new PostImageDAO();

    @Override
    protected void doGet(HttpServletRequest request, HttpServletResponse response)
            throws IOException {

        String pathInfo = request.getPathInfo();

        if (pathInfo == null || pathInfo.length() <= 1) {
            response.sendError(HttpServletResponse.SC_NOT_FOUND);
            return;
        }

        if (pathInfo.startsWith("/post/")) {

            String imageUrl = "/uploads" + pathInfo;

            try {
                PostImage image = postImageDAO.findByUrl(imageUrl);

                if (image != null && image.getImageData() != null) {

                    byte[] imageData = image.getImageData();

                    String contentType = image.getContentType();

                    response.setContentType(
                            contentType != null ? contentType : "application/octet-stream");

                    response.setHeader("X-Content-Type-Options", "nosniff");

                    response.setContentLengthLong(imageData.length);

                    response.getOutputStream().write(imageData);

                    return;
                }

            } catch (SQLException e) {

                getServletContext().log("게시글 이미지 조회 실패", e);

                response.sendError(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);

                return;
            }
        }

        Path file = FileUploadUtils.resolve(pathInfo.substring(1));

        if (file == null || !Files.isRegularFile(file)) {

            response.sendError(HttpServletResponse.SC_NOT_FOUND);

            return;
        }

        String contentType = getServletContext().getMimeType(file.getFileName().toString());

        response.setContentType(contentType != null ? contentType : "application/octet-stream");

        response.setHeader("X-Content-Type-Options", "nosniff");

        response.setContentLengthLong(Files.size(file));

        Files.copy(file, response.getOutputStream());
    }
}
