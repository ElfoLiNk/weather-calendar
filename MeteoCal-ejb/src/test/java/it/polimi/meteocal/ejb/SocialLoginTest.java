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
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import com.google.api.client.googleapis.javanet.GoogleNetHttpTransport;
import it.polimi.meteocal.entities.User;
import it.polimi.meteocal.util.AuthUtil;
import it.polimi.meteocal.util.ContextMocker;
import it.polimi.meteocal.util.PasswordHash;
import jakarta.faces.context.ExternalContext;
import jakarta.faces.context.FacesContext;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.Map;
import org.apache.http.impl.client.HttpClientBuilder;
import org.junit.After;
import org.junit.Before;
import org.junit.Test;
import org.mockito.MockedStatic;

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
    public void googleUrlCarriesTheState() {
        assertTrue(new HandleAuthGoogleImpl().getUrlLoginGoogle().contains("state=" + AuthUtil.getOauthState()));
    }

    @Test
    public void callbacksWithoutTheRightStateAreRefusedBeforeAnyRequest() {
        try (MockedStatic<GoogleNetHttpTransport> google = mockStatic(GoogleNetHttpTransport.class);
                MockedStatic<HttpClientBuilder> facebook = mockStatic(HttpClientBuilder.class)) {
            assertFalse(new HandleAuthGoogleImpl().doLoginGoogle("code", "forged"));
            assertFalse(new HandleAuthFacebookImpl().doLoginFacebook("code", "forged"));
            google.verifyNoInteractions();
            facebook.verifyNoInteractions();
        }
    }

    @Test
    public void socialAccountsGetAnUnguessablePassword() throws Exception {
        String hash = PasswordHash.createRandomHash();
        assertNotEquals(hash, PasswordHash.createRandomHash());
        assertFalse(PasswordHash.validatePassword("Mario.Rossi", hash));
    }

    @Test
    public void everyProviderUsesTheRandomPassword() throws Exception {
        for (Object provider : new Object[]{new HandleAuthGoogleImpl(), new HandleAuthTwitterImpl()}) {
            User user = new User();
            user.setFirstName("Mario");
            user.setLastName("Rossi");
            Method setter = provider.getClass().getDeclaredMethod("setHashedPassword", User.class);
            setter.setAccessible(true);
            setter.invoke(provider, user);
            assertFalse(PasswordHash.validatePassword("Mario.Rossi", user.getPassword()));
        }

        com.restfb.types.User facebookUser = new com.restfb.types.User();
        facebookUser.setId("1");
        facebookUser.setFirstName("Mario");
        facebookUser.setLastName("Rossi");
        Method setup = HandleAuthFacebookImpl.class
                .getDeclaredMethod("setupNewUser", com.restfb.types.User.class, String.class);
        setup.setAccessible(true);
        User user = (User) setup.invoke(new HandleAuthFacebookImpl(), facebookUser, "token");
        assertFalse(PasswordHash.validatePassword("Mario.Rossi", user.getPassword()));
    }
}
