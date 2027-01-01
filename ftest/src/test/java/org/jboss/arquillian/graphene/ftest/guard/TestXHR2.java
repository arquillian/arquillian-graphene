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
package org.jboss.arquillian.graphene.ftest.guard;

import static org.junit.Assert.assertEquals;

import java.net.URL;

import org.jboss.arquillian.container.test.api.Deployment;
import org.jboss.arquillian.container.test.api.RunAsClient;
import org.jboss.arquillian.drone.api.annotation.Drone;
import org.jboss.arquillian.graphene.Graphene;
import org.jboss.arquillian.graphene.ftest.Resource;
import org.jboss.arquillian.graphene.ftest.Resources;
import org.jboss.arquillian.junit.Arquillian;
import org.jboss.arquillian.test.api.ArquillianResource;
import org.jboss.shrinkwrap.api.spec.WebArchive;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;

/**
 * @author <a href="mailto:jhuska@redhat.com">Juraj Huska</a>
 */
@RunWith(Arquillian.class)
@RunAsClient
public class TestXHR2 {

    @ArquillianResource
    private URL contextRoot;

    @Drone
    private WebDriver browser;

    @FindBy
    private WebElement xhr1Trigger;

    @FindBy
    private WebElement xhr2Trigger;

    @FindBy
    private WebElement xhr3Trigger;

    @FindBy
    private WebElement response1;

    @FindBy
    private WebElement response2;

    @FindBy
    private WebElement response3;

    @Deployment
    public static WebArchive createTestArchive() {
        return Resources.inCurrentPackage().all().buildWar("test.war");
    }

    @Before
    public void loadPage() {
        Resource.inCurrentPackage().find("xhr2.html").loadPage(browser, contextRoot);
    }

    @Test
    public void test() {
        Graphene.guardAjax(xhr2Trigger).click();
        String response2Text = response2.getText();

        Graphene.guardAjax(xhr1Trigger).click();
        String response1Text = response1.getText();

        assertEquals("XHR 1 request successfull", response1Text);
        assertEquals("XHR 2 request successfull", response2Text);
    }

    /**
     * Pages and libraries listen with addEventListener, leave the async flag out
     * and ask for a response type; the guarded request has to behave as the browser's own.
     */
    @Test
    public void guardedRequestBehavesAsNative() {
        Graphene.guardAjax(xhr3Trigger).click();

        assertEquals("XHR 3 request successfull", response3.getText());
    }

}