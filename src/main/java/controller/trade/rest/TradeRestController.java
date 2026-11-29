package controller.trade.rest;

import controller.Controller;
import controller.JsonUtils;
import controller.UserSessionUtils;
import domain.Trade;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.ArrayList;
import java.util.Map;
import service.TradeManager;
import service.exception.MethodNotAllowedException;

public class TradeRestController implements Controller {
    @Override
    public String execute(HttpServletRequest request, HttpServletResponse response)
            throws Exception {
        String userId = UserSessionUtils.getCurrentUserId(request);

        if (request.getMethod().equals("POST")) {
            Map<?, ?> body = JsonUtils.readBody(request, Map.class);
            Long postId = TradeResponse.toLong(body.get("postId"));
            String sellerId = TradeResponse.toStr(body.get("sellerId"));

            Trade trade = TradeManager.getInstance().applyTrade(postId, userId, sellerId);
            request.setAttribute("status", HttpServletResponse.SC_CREATED);
            request.setAttribute("result", TradeResponse.toTradeSummaryMap(trade, userId));
            return null;
        }

        if (request.getMethod().equals("GET")) {
            var result = new ArrayList<>();
            for (Trade trade : TradeManager.getInstance().findMyTradeList(userId)) {
                result.add(TradeResponse.toTradeSummaryMap(trade, userId));
            }
            request.setAttribute("result", result);
            return null;
        }

        throw new MethodNotAllowedException("지원하지 않는 요청이에요");
    }
}
