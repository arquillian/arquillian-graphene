/**
 * JBoss, Home of Professional Open Source
 * Copyright 2027, Red Hat, Inc. and individual contributors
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
package org.jboss.arquillian.graphene.ftest.primefaces;

import static org.junit.Assert.assertEquals;

import java.net.URL;
import java.util.List;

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
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.FindBy;
import org.primefaces.selenium.component.InputText;

import qualifier.Browser1;

/**
 * PrimeFaces Selenium components are declared and created as any page fragment.
 * The page only has the markup of PrimeFaces, which is enough for what the components read here.
 */
@RunWith(Arquillian.class)
@RunAsClient
public class TestPrimeSeleniumComponents {
    @ArquillianResource
    private URL contextRoot;

    @Drone
    private WebDriver browser;

    @FindBy(id = "form:name")
    private InputText name;

    @FindBy(className = "ui-inputtext")
    private List<InputText> inputs;

    @Browser1
    @Drone
    private WebDriver otherBrowser;

    @Browser1
    @FindBy(id = "form:city")
    private InputText cityInOtherBrowser;

    @Deployment
    public static WebArchive createTestArchive() {
        return Resources.inCurrentPackage().all().buildWar("test.war");
    }

    @Before
    public void loadPage() {
        Resource.inCurrentPackage().find("components.html").loadPage(browser, contextRoot);
    }

    @Test
    public void componentsKnowTheirRootAndBrowser() {
        assertEquals("form:name", name.getId());
        assertEquals("Name", name.getAssignedLabelText());
        assertEquals("form:city", inputs.get(1).getId());
        assertEquals("City", Graphene.createPageFragment(InputText.class, browser.findElement(By.id("form:city")))
            .getAssignedLabelText());
    }

    @Test
    public void componentUsesTheBrowserItIsDeclaredFor() {
        browser.get("about:blank");
        Resource.inCurrentPackage().find("components.html").loadPage(otherBrowser, contextRoot);

        assertEquals("City", cityInOtherBrowser.getAssignedLabelText());
    }
}
