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
package org.jboss.arquillian.graphene.spi.enricher;

import java.util.Optional;

import org.openqa.selenium.WebElement;

/**
 * Lets an extension create page fragments its own way, for example components of another testing library,
 * wherever Graphene would otherwise create them: in annotated fields, in lists of them and on request.
 */
public interface PageFragmentProvider {
    /**
     * @return the page fragment with the given root, or empty when the type is not this provider's to create
     */
    <T> Optional<T> createPageFragment(Class<T> type, WebElement root);
}
