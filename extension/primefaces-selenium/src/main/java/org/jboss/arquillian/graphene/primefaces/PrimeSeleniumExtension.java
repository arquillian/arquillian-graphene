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
package org.jboss.arquillian.graphene.primefaces;

import java.util.Optional;

import org.jboss.arquillian.core.api.annotation.Observes;
import org.jboss.arquillian.core.spi.LoadableExtension;
import org.jboss.arquillian.drone.api.annotation.Default;
import org.jboss.arquillian.graphene.context.GrapheneContext;
import org.jboss.arquillian.graphene.spi.enricher.PageFragmentProvider;
import org.jboss.arquillian.test.spi.event.suite.Before;
import org.openqa.selenium.HasCapabilities;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Interactive;
import org.primefaces.selenium.AbstractPrimePageFragment;
import org.primefaces.selenium.spi.PrimePageFragmentFactory;
import org.primefaces.selenium.spi.WebDriverProvider;

/**
 * Lets tests declare PrimeFaces Selenium components the same way as Graphene page fragments,
 * and lets those components and the {@code PrimeSelenium} utilities use the browser of the test.
 */
public class PrimeSeleniumExtension implements LoadableExtension, PageFragmentProvider {
    @Override
    public void register(ExtensionBuilder builder) {
        builder.observer(PrimeSeleniumExtension.class);
        builder.service(PageFragmentProvider.class, PrimeSeleniumExtension.class);
    }

    /**
     * PrimeFaces Selenium keeps its browser per thread. This one follows the browser Graphene is using,
     * so it is good for the whole test, even before that browser is started.
     * It has to be there before the test is enriched, as components keep the browser they are created with.
     */
    void useBrowserOfTest(@Observes(precedence = 100) Before event) {
        WebDriverProvider.set(GrapheneContext.getContextFor(Default.class)
            .getWebDriver(JavascriptExecutor.class, HasCapabilities.class, Interactive.class));
    }

    @Override
    public <T> Optional<T> createPageFragment(Class<T> type, WebElement root) {
        return Optional.of(type).filter(AbstractPrimePageFragment.class::isAssignableFrom)
            .map(component -> type.cast(PrimePageFragmentFactory.create(component.asSubclass(AbstractPrimePageFragment.class), root)));
    }
}
