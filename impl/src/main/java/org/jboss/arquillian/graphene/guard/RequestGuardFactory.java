/**
 * JBoss, Home of Professional Open Source
 * Copyright 2013, Red Hat, Inc. and individual contributors
 * by the @authors tag. See the copyright.txt in the distribution for a
 * full listing of individual contributors.
 *
 * This is free software; you can redistribute it and/or modify it
 * under the terms of the GNU Lesser General Public License as
 * published by the Free Software Foundation; either version 2.1 of
 * the License, or (at your option) any later version.
 *
 * This software is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU
 * Lesser General Public License for more details.
 *
 * You should have received a copy of the GNU Lesser General Public
 * License along with this software; if not, write to the Free
 * Software Foundation, Inc., 51 Franklin St, Fifth Floor, Boston, MA
 * 02110-1301 USA, or see the FSF site: http://www.fsf.org.
 */
package org.jboss.arquillian.graphene.guard;

import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.jboss.arquillian.graphene.context.GrapheneContext;
import org.jboss.arquillian.graphene.page.document.Document;
import org.jboss.arquillian.graphene.proxy.GrapheneProxy;
import org.jboss.arquillian.graphene.proxy.GrapheneProxyInstance;
import org.jboss.arquillian.graphene.proxy.Interceptor;
import org.jboss.arquillian.graphene.proxy.InvocationContext;
import org.jboss.arquillian.graphene.request.RequestGuard;
import org.jboss.arquillian.graphene.request.RequestGuardException;
import org.jboss.arquillian.graphene.request.RequestState;
import org.jboss.arquillian.graphene.request.RequestType;
import org.jboss.arquillian.graphene.wait.FluentWait;
import org.openqa.selenium.TimeoutException;
import org.openqa.selenium.WebDriver;

import static org.jboss.arquillian.graphene.Graphene.waitAjax;

/**
 * @author <a href="mailto:jpapouse@redhat.com">Jan Papousek</a>
 */
public class RequestGuardFactory {

    /**
     * How long a guard of an XHR request or of no request first polls quickly. Most XHR requests finish within it,
     * so the guard notices that they are done right away instead of a whole polling interval later.
     * HTTP guards poll as before, since they wait across a page load.
     */
    private static final long QUICK_POLLING_WINDOW_MILLIS = 200;
    private static final long QUICK_POLLING_INTERVAL_MILLIS = 10;

    private final RequestGuard guard;
    private final Document document;
    private final FluentWait<WebDriver, Void> waitGuard;
    private final FluentWait<WebDriver, Void> quickWaitGuard;
    private final long timeoutMillis;
    private final long pollingInterval;
    private final GrapheneContext context;
    private final DocumentReady documentReady = new DocumentReady();
    private final RequestIsDone requestIsDone = new RequestIsDone();
    private final RequestChange requestChange = new RequestChange();


    public RequestGuardFactory(RequestGuard guard, Document document, GrapheneContext context) {
        this.guard = guard;
        this.document = document;
        this.context = context;
        long waitGuardInterval = context.getConfiguration().getWaitGuardInterval();
        this.timeoutMillis = TimeUnit.SECONDS.toMillis(waitGuardInterval);
        this.pollingInterval = Math.min(waitGuardInterval * 100, 200);
        this.waitGuard = newWait(timeoutMillis, pollingInterval);
        this.quickWaitGuard = newWait(QUICK_POLLING_WINDOW_MILLIS, QUICK_POLLING_INTERVAL_MILLIS);
    }

    private static FluentWait<WebDriver, Void> newWait(long timeout, long polling) {
        return waitAjax()
            .withTimeout(timeout, TimeUnit.MILLISECONDS)
            .pollingEvery(polling, TimeUnit.MILLISECONDS);
    }

    /**
     * Returns the guarded object checking whether the request of the given type is done during each method invocation. If the
     * request is not found, the {@link RequestGuardException} is thrown.
     *
     * @param <T> type of the given target
     * @param target object to be guarded
     * @param requestExpected the request type being checked after each method invocation
     * @param strict indicates that the expected request type can be interleaved by another type
     * @return the guarded object
     */
    public <T> T guard(T target, final RequestType requestExpected, final boolean strict) {
        if (requestExpected == null) {
            throw new IllegalArgumentException("The paremeter [requestExpected] is null.");
        }
        if (target == null) {
            throw new IllegalArgumentException("The paremeter [target] is null.");
        }
        GrapheneProxyInstance proxy;
        if (GrapheneProxy.isProxyInstance(target)) {
            proxy = (GrapheneProxyInstance) ((GrapheneProxyInstance) target).copy();
        } else {
            proxy = (GrapheneProxyInstance) GrapheneProxy.getProxyForTarget(context, target);
        }
        proxy.registerInterceptor(new Interceptor() {
            @Override
            public Object intercept(InvocationContext context) throws Throwable {

                guard.clearRequestDone();

                Object result = context.invoke();

                RequestType requestType;

                if (strict) {
                    requestType = waitForRequestChange();
                } else {
                    requestType = waitForRequestType(requestExpected);
                }

                if (requestType.equals(requestExpected)) {
                    waitForRequestFinished();
                } else {
                    throw new RequestGuardException(requestExpected, requestType);
                }

                return result;
            }

            @Override
            public int getPrecedence() {
                return 0;
            }

            private RequestType waitForRequestChange() {
                try {
                    return until(requestChange, requestExpected);
                } catch (TimeoutException e) {
                    return RequestType.NONE;
                }
            }

            private RequestType waitForRequestType(RequestType requestType) {
                try {
                    return until(new RequestTypeDone(requestExpected), requestExpected);
                } catch (TimeoutException e) {
                    return guard.getRequestType();
                }
            }

            private void waitForRequestFinished() {
                switch (requestExpected) {

                    case HTTP:
                        waitGuard.withMessage("Document didn't become ready").until(documentReady);
                        return;

                    case XHR:
                        until(requestIsDone, requestExpected);
                        return;

                    case NONE:
                        return;
                }
            }
        });
        return (T) proxy;
    }

    /**
     * Waits for the condition within the guard's timeout. Except for HTTP requests, it polls quickly at first
     * and then at the guard's usual interval for whatever is left of the timeout.
     */
    private <V> V until(Function<WebDriver, V> condition, RequestType requestExpected) {
        if (requestExpected == RequestType.HTTP) {
            return waitGuard.until(condition);
        }
        long start = System.nanoTime();
        try {
            return quickWaitGuard.until(condition);
        } catch (TimeoutException e) {
            long remainingMillis = timeoutMillis - TimeUnit.NANOSECONDS.toMillis(System.nanoTime() - start);
            if (remainingMillis <= 0) {
                throw e;
            }
            return newWait(remainingMillis, pollingInterval).until(condition);
        }
    }

    private class DocumentReady implements Function<WebDriver, Boolean> {
        @Override
        public Boolean apply(WebDriver driver) {
            return "complete".equals(document.getReadyState());
        }
    }

    private class RequestIsDone implements Function<WebDriver, Boolean> {
        @Override
        public Boolean apply(WebDriver driver) {
            RequestState state = guard.getRequestState();
            return RequestState.DONE.equals(state);
        }
    }

    private class RequestChange implements Function<WebDriver, RequestType> {
        @Override
        public RequestType apply(WebDriver driver) {
            RequestType type = guard.getRequestType();
            return (RequestType.NONE.equals(type)) ? null : type;
        }
    }

    private class RequestTypeDone implements Function<WebDriver, RequestType> {

        private RequestType requestExpected;

        RequestTypeDone(RequestType requestExpected) {
            this.requestExpected = requestExpected;
        }

        @Override
        public RequestType apply(WebDriver driver) {
            RequestType type = guard.getRequestType();
            if (!requestExpected.equals(type)) {
                return null;
            }
            return type;
        }
    }
}