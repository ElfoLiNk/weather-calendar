package it.polimi.meteocal.ejb;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotEquals;
import static org.junit.Assert.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import it.polimi.meteocal.util.AuthUtil;
import it.polimi.meteocal.util.ContextMocker;
import it.polimi.meteocal.util.PasswordHash;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.util.HashMap;
import java.util.Map;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;

public class SocialLoginTest {

    private FacesContext context;

    @Before
    public void setUp() {
        Map<String, Object> attributes = new HashMap<>();
        HttpSession session = mock(HttpSession.class);
        when(session.getId()).thenReturn("SESSION-ID");
        when(session.getAttribute(anyString())).thenAnswer(i -> attributes.get(i.<String>getArgument(0)));
        doAnswer(i -> attributes.put(i.getArgument(0), i.getArgument(1)))
                .when(session).setAttribute(anyString(), any());
        HttpServletRequest request = mock(HttpServletRequest.class);
        when(request.getSession()).thenReturn(session);
        when(request.getSession(anyBoolean())).thenReturn(session);
        ExternalContext external = mock(ExternalContext.class);
        when(external.getRequest()).thenReturn(request);
        when(external.getSession(anyBoolean())).thenReturn(session);
        context = ContextMocker.mockFacesContext();
        when(context.getExternalContext()).thenReturn(external);
    }

    @After
    public void tearDown() {
        context.release();
    }

    @Test
    public void onlyTheStateOfThisSessionIsValid() {
        assertFalse(AuthUtil.isOauthStateValid(""));
        String state = AuthUtil.getOauthState();
        assertEquals(state, AuthUtil.getOauthState());
        assertTrue(AuthUtil.isOauthStateValid(state));
        assertFalse(AuthUtil.isOauthStateValid(state + "x"));
        assertFalse(AuthUtil.isOauthStateValid(null));
    }

    @Test
    public void facebookUrlCarriesTheStateAndNotTheSessionId() {
        String url = new HandleAuthFacebookImpl().getUrlLoginFacebook();
        assertTrue(url.endsWith("&state=" + AuthUtil.getOauthState()));
        assertFalse(url.contains("SESSION-ID"));
    }

    @Test
    public void callbacksWithoutTheRightStateAreRefused() {
        assertFalse(new HandleAuthGoogleImpl().doLoginGoogle("code", "forged"));
        assertFalse(new HandleAuthFacebookImpl().doLoginFacebook("code", "forged"));
    }

    @Test
    public void socialAccountsGetAnUnguessablePassword() throws Exception {
        String hash = PasswordHash.createRandomHash();
        assertNotEquals(hash, PasswordHash.createRandomHash());
        assertFalse(PasswordHash.validatePassword("Mario.Rossi", hash));
    }
}
