/**
 *  Copyright (C) 2002-2024   The FreeCol Team
 *
 *  This file is part of FreeCol.
 *
 *  FreeCol is free software: you can redistribute it and/or modify
 *  it under the terms of the GNU General Public License as published by
 *  the Free Software Foundation, either version 2 of the License, or
 *  (at your option) any later version.
 *
 *  FreeCol is distributed in the hope that it will be useful,
 *  but WITHOUT ANY WARRANTY; without even the implied warranty of
 *  MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 *  GNU General Public License for more details.
 *
 *  You should have received a copy of the GNU General Public License
 *  along with FreeCol.  If not, see <http://www.gnu.org/licenses/>.
 */

package net.sf.freecol.common.resources;

import java.io.File;

import junit.framework.TestCase;


public class SZAResourceTest extends TestCase {

    private static final String SZA_FILE
        = "data/default/resources/images/units/ship/privateer-attack.sza";

    /**
     * Resources added after the initial preload (mods loaded from a
     * savegame) must load their default animation on demand.
     */
    public void testDefaultAnimationWithoutPreload() {
        SZAResource r = new SZAResource("test.attack",
            new File(SZA_FILE).toURI());
        assertNotNull(r.getSimpleZippedAnimation());
    }

    /**
     * A missing animation must not cause a NullPointerException when a
     * scaled version is requested.
     */
    public void testMissingAnimationWithoutPreload() {
        SZAResource r = new SZAResource("test.missing",
            new File("test/data/no-such-animation.sza").toURI());
        assertNull(r.getSimpleZippedAnimation());
        assertNull(r.getSimpleZippedAnimation(0.5f));
    }
}
