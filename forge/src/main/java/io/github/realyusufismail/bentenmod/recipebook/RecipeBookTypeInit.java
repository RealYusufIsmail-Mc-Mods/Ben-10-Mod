/*
 * Copyright 2026 Yusuf Ismail
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package io.github.realyusufismail.bentenmod.recipebook;

import net.minecraft.world.inventory.RecipeBookType;

public class RecipeBookTypeInit {
    public static RecipeBookType OMNITRIX_CRAFTER = RecipeBookType.create("omnitrix_crafter");

    /**
     * Creates the type at startup. A server sends its recipe book settings as one entry for each
     * type, so a server without this one can't be joined.
     */
    public static void init() {}
}
