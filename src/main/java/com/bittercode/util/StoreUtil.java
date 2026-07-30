package com.bittercode.util;

import java.io.PrintWriter;

import javax.servlet.http.HttpServletRequest;
import javax.servlet.http.HttpSession;

import com.bittercode.model.UserRole;
import com.bittercode.service.SessionManager;
import com.bittercode.service.impl.RedisSessionManager;

/**
 * Store Util File To Store Commonly used methods
 * Updated to use Azure Cache for Redis for distributed session management
 */
public class StoreUtil {

    // Redis session manager for distributed session storage
    private static final SessionManager sessionManager = RedisSessionManager.getInstance();

    /**
     * Check if the User is logged in with the requested role
     * Uses Redis session store instead of HTTP session for cloud-native stateless architecture
     */
    public static boolean isLoggedIn(UserRole role, HttpSession session) {
        String sessionId = session.getId();
        return sessionManager.hasAttribute(sessionId, role.toString());
    }

    /**
     * Modify the active tab in the page menu bar
     */
    public static void setActiveTab(PrintWriter pw, String activeTab) {

        pw.println("<script>document.getElementById(activeTab).classList.remove(\"active\");activeTab=" + activeTab
                + "</script>");
        pw.println("<script>document.getElementById('" + activeTab + "').classList.add(\"active\");</script>");

    }

    /**
     * Add/Remove/Update Item in the cart using Redis session storage
     * Cart items are stored in Azure Cache for Redis for distributed state management
     */
    public static void updateCartItems(HttpServletRequest req) {
        String selectedBookId = req.getParameter("selectedBookId");
        HttpSession session = req.getSession();
        String sessionId = session.getId();
        
        if (selectedBookId != null) { // add item to the cart

            // Items will contain comma separated bookIds that needs to be added in the cart
            String items = sessionManager.getAttributeAsString(sessionId, "items");
            
            if (req.getParameter("addToCart") != null) { // add to cart
                if (items == null || items.length() == 0)
                    items = selectedBookId;
                else if (!items.contains(selectedBookId))
                    items = items + "," + selectedBookId; // if items already contains bookId, don't add it

                // set the items in Redis session to be used later
                sessionManager.setAttribute(sessionId, "items", items);

                /*
                 * Quantity of each item in the cart will be stored in Redis as:
                 * Prefixed with qty_ following its bookId
                 * For example 2 no. of book with id 'myBook' in the cart will be
                 * stored in Redis as qty_myBook=2
                 */
                int itemQty = 0;
                Integer qtyValue = sessionManager.getAttribute(sessionId, "qty_" + selectedBookId, Integer.class);
                if (qtyValue != null)
                    itemQty = qtyValue;
                itemQty += 1;
                sessionManager.setAttribute(sessionId, "qty_" + selectedBookId, itemQty);
            } else { // remove from the cart
                int itemQty = 0;
                Integer qtyValue = sessionManager.getAttribute(sessionId, "qty_" + selectedBookId, Integer.class);
                if (qtyValue != null)
                    itemQty = qtyValue;
                    
                if (itemQty > 1) {
                    itemQty--;
                    sessionManager.setAttribute(sessionId, "qty_" + selectedBookId, itemQty);
                } else {
                    sessionManager.removeAttribute(sessionId, "qty_" + selectedBookId);
                    if (items != null) {
                        items = items.replace(selectedBookId + ",", "");
                        items = items.replace("," + selectedBookId, "");
                        items = items.replace(selectedBookId, "");
                        sessionManager.setAttribute(sessionId, "items", items);
                    }
                }
            }
        }

    }
}
