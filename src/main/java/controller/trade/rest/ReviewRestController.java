package controller.trade.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import domain.Review;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import service.TradeManager;
import service.exception.MethodNotAllowedException;

public class ReviewRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        if (request.getMethod().equals("POST")) {
            String writerId = UserSessionUtils.getCurrentUserId(request);
            Long tradeId = JsonUtils.parseId((String) request.getAttribute("tradeId"));
            Map<?, ?> body = JsonUtils.readBody(request, Map.class);

            Object ratingObj = body.get("rating");
            double rating = ratingObj instanceof Number ? ((Number) ratingObj).doubleValue() : 5.0;

            List<String> tags = new ArrayList<>();
            if (body.get("tags") instanceof List<?> rawTags) {
                for (Object item : rawTags) {
                    if (item != null) {
                        tags.add(String.valueOf(item));
                    }
                }
            }

            Review review =
                    TradeManager.getInstance().createReview(tradeId, writerId, rating, tags);
            request.setAttribute("status", HttpServletResponse.SC_CREATED);
            request.setAttribute("result", TradeResponse.toReviewMap(review));
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
